# Converting Pingo to an Android App — Step-by-Step

This is a **plan only** — no code in this repo was changed to produce it. It
expands `pingo-architecture.md` §18 into concrete, ordered steps for building
the native Android client against the backend that already exists in this
repo. The backend needs **one small addition** (a real FCM adapter — step 8)
and otherwise needs no redesign; everything else is new Android-side work.

> **Status.** The Android app that exists now (`android/`, see the README) took a shorter route than
> this plan: the web app runs inside a WebView, and a native foreground service watches the places, decides
> on the phone when you arrive or leave, and shows the alerts, alarm, quiet mode and parking spot. It needs
> no FCM and no new backend code. The plan below stays as the option for a fully native screen set later.

---

## Corrections (checked against the code)

Where the steps below disagree with this list, this list is right:

- Login and refresh return **no refresh token in the JSON body**, only cookies.
  Use an OkHttp `CookieJar` and send `X-CSRF-Token`, or change the backend (step 3).
- There are **no idempotency keys** (step 6) and **no ETag / `If-None-Match`** (step 5).
- The Web Push payload is `{title, body, reminderId}`, not `items` (step 7).
- `/geofence/check` now tracks inside/outside. Report **both** `ENTER` and `EXIT`
  transitions and send `timeZone` (step 4). The server counts "left" only beyond
  radius + max(25 m, 20%), so register exit geofences at least that large.

---

## Why this is additive, not a rewrite

The backend was already built so this migration wouldn't require touching
`/api/v1`'s contract:

- Auth is stateless JWT + refresh (§7) — no server-side session to port.
- `POST /geofence/check` is provider-agnostic — the web foreground poller and
  a future Android background worker call the **exact same endpoint**
  (§8/§11).
- `devices.platform`/`devices.push_provider` already accept `ANDROID`/`FCM`
  as valid enum values (§6) — no schema migration needed.
- Notification delivery sits behind `NotificationPort` (§9); `FcmAdapter`
  exists today as a stub that throws — it just needs a real implementation
  (step 8), not a new abstraction.

---

## Step 1 — Scaffold the Android project

1. New Android Studio project, Kotlin, minSdk 26+ (required for
   `GeofencingClient` reliability; Play Services geofencing technically
   supports lower but 26+ avoids known OEM background-limit issues).
2. Add dependencies: Retrofit + OkHttp + Moshi/kotlinx.serialization,
   `com.google.android.gms:play-services-location`, WorkManager,
   Room, `androidx.security:security-crypto` (Keystore-backed prefs),
   Firebase (`firebase-messaging`).
3. Package structure mirrors the web client's `features/` slices
   (`auth`, `reminders`, `map`, `notifications`, `geofence`) so the mental
   model transfers from `pingo-web` — not a technical requirement, just keeps
   the two clients easy to reason about side by side.

## Step 2 — Generate the API client from the same source of truth

1. Backend already serves an OpenAPI spec: `GET /api/v1/openapi`.
2. Generate Kotlin data classes + Retrofit interfaces from it (e.g.
   `openapi-generator-cli generate -g kotlin -i http://localhost:8080/api/v1/openapi`).
3. Regenerate whenever the backend's DTOs change — this is what keeps the
   Android and web clients contractually in sync with zero duplicated
   hand-written models (architecture doc's stated goal for doing this at
   all).

## Step 3 — Auth

1. Implement `POST /auth/register` and `POST /auth/login` exactly as
   documented in [`pingo-web/README.md`](./pingo-web/README.md)'s endpoint
   table — the contract is identical for both clients.
2. **Storage differs from web, logic doesn't:**
   - Access token: in memory only (same rule as web — never persisted).
   - Refresh token: web gets it via an httpOnly cookie automatically; Android
     has no cookie jar concept that matches, so call `/auth/login` with
     `Accept: application/json` and store the returned refresh token in
     `EncryptedSharedPreferences` (Keystore-backed). This requires **no
     backend change** — the backend already returns tokens in the JSON body;
     the cookie is just an additional delivery mechanism for browsers.
   - Skip the CSRF double-submit dance (`X-CSRF-Token`) entirely — that
     exists only because the *web* refresh flow is cookie-authenticated.
     Android's refresh call authenticates with a token in the request body
     instead, so it isn't subject to CSRF in the first place.
3. Implement the "refresh once, retry" interceptor described in
   `pingo-web/README.md` (OkHttp `Authenticator` is the natural fit) —
   rotation and reuse-detection semantics on the server are unchanged from
   web (§7).

## Step 4 — Background geofencing (the actual headline feature)

This is what a browser tab structurally cannot do — see architecture doc §8
for why the web client is a "best-effort, keep the tab open" story and
Android is the real fix.

1. **Permissions rationale screen first.** Before requesting
   `ACCESS_BACKGROUND_LOCATION` (Android 10+), show an in-app explanation
   screen — Play Store review requires this, and it's also just good UX.
   Gracefully degrade to foreground-only geofencing if declined.
2. **Local reminder cache → geofence registration.** Whenever the locally
   cached reminder list changes (see step 6), diff it against currently
   registered geofences and call `GeofencingClient.addGeofences()` /
   `removeGeofences()` to reconcile. Play Services caps this at **100
   geofences per app** — if a user has more enabled reminders than that,
   prioritize by last-triggered/proximity and register a subset, or expose
   the limit as a client-side validation message.
3. **Transition handling:** register a `PendingIntent` → `BroadcastReceiver`
   for `GEOFENCE_TRANSITION_ENTER`. On receipt, enqueue a `WorkManager` job
   (not a direct network call — `WorkManager` survives process death and
   retries with backoff, which a bare coroutine doesn't).
4. **The WorkManager job calls `POST /geofence/check`** with the device's
   current lat/lng and (optionally) the `reminderId` from the geofence
   transition — the *same* endpoint and request shape the web client already
   uses (§11's sequence diagram is explicitly written to cover both callers).
   The server re-evaluates authoritatively regardless of what the client
   claims triggered.
5. **Re-register on boot:** geofences don't survive a device reboot. Add a
   `BOOT_COMPLETED` receiver that re-reads the local Room cache and
   re-registers every active geofence.
6. **Battery optimization:** on first background-location grant, prompt
   OEM-specific battery-optimization exemption (Xiaomi/Samsung/etc. are
   known to kill background geofence receivers more aggressively than stock
   Android) — document this as a known pitfall in-app, per §18.

## Step 5 — Offline-first local store

1. Room database with a `reminders` + `reminder_items` table shaped like the
   backend's DTOs (generated types from step 2 make this close to
   copy-paste).
2. A sync worker (WorkManager, periodic + on-connectivity-change) that:
   - Pulls `GET /reminders` (use `If-None-Match` — the backend already
     supports conditional GET per §14 — to skip re-downloading unchanged
     data on metered connections).
   - Reconciles local Room rows against the server response.
   - Feeds step 4's geofence-registration reconciliation.
3. This is the same "cache-then-sync" shape the PWA's IndexedDB layer
   already uses — not a new pattern, just a native reimplementation of one
   that already exists on web (§14).

## Step 6 — Idempotent writes

`POST /reminders` and friends already accept an optional client-generated
idempotency key (§14) — send one from Android on every mutating call so a
flaky mobile network retry can't create duplicate reminders. This needs no
backend change; it's already honored.

## Step 7 — Push notifications (Android side)

1. Initialize Firebase, obtain the FCM registration token.
2. `POST /devices` with `{platform: "ANDROID", pushToken: <fcmToken>, pushProvider: "FCM"}`
   — the exact same endpoint web uses for its Web Push subscription, per the
   unified `Device` concept (§6/§14). No backend change needed for this call.
3. Handle `onMessageReceived` in a `FirebaseMessagingService`: build a local
   notification from the payload (`{title, items, reminderId}` — see the
   `WebPushPayload` shape in `notification/infrastructure/WebPushAdapter.java`
   for the field names the backend already sends over Web Push; FCM should
   mirror the same shape once step 8 is done).
4. Handle token refresh (`onNewToken`) by re-calling `POST /devices` — old
   tokens become stale silently, so this should run on every app start, not
   just once.

## Step 8 — The one required backend change

`notification/infrastructure/FcmAdapter.java` currently throws
`NotificationDeliveryException("FCM delivery is not implemented yet")` —
that's the single piece of backend work this migration actually requires:

1. Add the Firebase Admin SDK dependency (`com.google.firebase:firebase-admin`).
2. Add a `FIREBASE_SERVICE_ACCOUNT_JSON` (or key-file-path) config entry next
   to the existing `pingo.webpush.*` block in `application.yml`.
3. Implement `FcmAdapter.send()`: build a high-priority FCM **data** message
   (not a notification message — data messages let the OS wake the app
   reliably even in Doze mode, per §9's "Channel abstraction" note) from the
   same `PushMessage` record `WebPushAdapter` already consumes.
4. No other module changes: `NotificationDispatchService` already picks the
   adapter by `device.pushProvider()` (§9) — once `FcmAdapter.supports("FCM")`
   returns real delivery instead of throwing, Android devices start
   receiving pushes with zero changes anywhere else in `notification/` or
   `geofence/`.

## Step 9 — Rollout

1. Land steps 1–7 behind an internal test track first; keep web as the
   primary client until Android's background-geofencing reliability is
   validated across a few OEMs (battery-optimization behavior varies a lot).
2. API versioning is already in place (§5.2/§14) — Android can lag a backend
   version behind web without breaking, since Play Store releases can't be
   pushed as instantly as a web deploy. No coordination required beyond not
   breaking `/api/v1` while Android catches up.
3. Play Store review: background location access needs the permissions
   rationale flow from step 4 and a completed "Prominent Disclosure" form —
   budget review time for this specifically, it's a common rejection reason.

---

## Summary: what's new vs. what's untouched

| | New work | Unchanged |
|---|---|---|
| Backend | `FcmAdapter` real implementation (step 8) | Auth, reminder CRUD, `/geofence/check` contract, DB schema, all other modules |
| Client | Entire Android app (Kotlin, Retrofit, Room, WorkManager, Geofencing API, FCM) | — |
