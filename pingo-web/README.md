# pingo-web (frontend spec — not implemented)

This directory intentionally contains no frontend code. (A minimal web app does
ship with the backend, in `../src/main/resources/static`.) This README is the
spec a frontend implementation should follow: the intended architecture
(condensed from [`pingo-architecture.md`](../pingo-architecture.md) §4/§17)
and the **complete, as-built** `/api/v1/*` contract from the
[backend in this repo](../README.md) to build against.

## Stack

| Concern | Choice |
|---|---|
| Framework | React 18 + TypeScript, built with Vite, packaged as an installable PWA |
| Routing | React Router v6 |
| Server-state | TanStack Query (React Query) — caching, retries, optimistic updates |
| Client/UI state | Zustand (map viewport, filters, UI flags) |
| Forms & validation | React Hook Form + Zod — mirror the backend's Bean Validation rules (radius 50–5000m, etc.) so client-side errors match server-side truth |
| Styling | Tailwind CSS + shadcn/ui |
| Map | Mapbox GL JS via `react-map-gl` (vector tiles, geocoding widget, native Android SDK parity for a future port — see architecture doc §4a) |
| API client | Generate from the backend's OpenAPI spec: `http://localhost:8080/api/v1/openapi` → `openapi-typescript` |
| Auth storage | Access token in memory only (JS variable — **never** localStorage/sessionStorage); refresh token arrives in an httpOnly cookie the browser manages automatically |
| Offline | Service worker (Workbox via `vite-plugin-pwa`) caching the app shell + last-fetched reminder list in IndexedDB; Web Push subscription for notifications |

### Recommended folder structure

```
pingo-web/
├── src/
│   ├── features/
│   │   ├── auth/            # LoginForm, RegisterForm, useAuth store
│   │   ├── reminders/       # ReminderList, ReminderForm, useReminders (TanStack Query)
│   │   ├── map/             # MapView, MarkerLayer, RadiusCircle, LocationSearch
│   │   └── notifications/   # push subscription setup, notification history view
│   ├── shared/
│   │   ├── api/              # generated OpenAPI client, fetch wrapper, auth interceptor
│   │   ├── components/       # shadcn/ui-based shared components
│   │   └── lib/                # zod schemas mirrored from backend DTOs
│   ├── app/
│   │   ├── routes.tsx
│   │   └── providers.tsx     # QueryClientProvider, ThemeProvider
│   └── main.tsx
├── public/
│   ├── manifest.json
│   └── service-worker.ts     # Workbox config, push event handler
└── vite.config.ts
```

### Environment variables

| Variable | Purpose |
|---|---|
| `VITE_API_BASE_URL` | e.g. `http://localhost:8080/api/v1` |
| `VITE_MAPBOX_ACCESS_TOKEN` | Public, domain-restricted Mapbox token — used **only** for map tile rendering and search-as-you-type. Saving a reminder always goes through the backend's `/locations/search` proxy instead (see below), so this token never needs write/geocode scope. |

## Auth flow the frontend must implement

1. `POST /auth/register`, then `POST /auth/login` → response body has the
   access token; keep it in memory (a module-level variable or a
   non-persisted store), never in storage.
2. The response also sets two cookies: `refreshToken` (httpOnly — invisible
   to JS, sent automatically by the browser) and `csrfToken` (readable).
   Every request to `/auth/refresh` or `/auth/logout` must include
   `credentials: 'include'` **and** echo the `csrfToken` cookie value back as
   an `X-CSRF-Token` header, or the backend rejects it with
   `INVALID_REFRESH_TOKEN`.
3. On a `401` from any other endpoint, call `POST /auth/refresh` once, update
   the in-memory access token from the response, and retry the original
   request. If refresh also fails, drop to the login screen.
4. `POST /auth/logout` revokes the refresh token and clears both cookies.

## Full endpoint contract

Base path: `/api/v1`. Every endpoint except the four marked **public** requires
`Authorization: Bearer <accessToken>`. Errors use one envelope shape
everywhere:

```json
{
  "timestamp": "2026-08-08T10:15:00Z",
  "status": 404,
  "error": "REMINDER_NOT_FOUND",
  "message": "Reminder with id ... was not found",
  "path": "/api/v1/reminders/...",
  "traceId": "a1b2c3d4"
}
```

Paginated list endpoints all return the same envelope:

```json
{ "content": [ /* … */ ], "page": 0, "size": 20, "totalElements": 42, "totalPages": 3 }
```

### Auth

| Method | Path | Auth | Body | Response |
|---|---|---|---|---|
| POST | `/auth/register` | public | `{email, password, fullName}` | `201` → `{id, email, fullName, role, emailVerified}` |
| POST | `/auth/login` | public | `{email, password, deviceId?}` | `200` → `{accessToken, user}` + sets `refreshToken`/`csrfToken` cookies |
| POST | `/auth/refresh` | public (cookie + `X-CSRF-Token`) | — | `200` → `{accessToken, user}`, rotates both cookies |
| POST | `/auth/logout` | cookie | — | `204`, clears both cookies |
| GET | `/users/me` | Bearer | — | `{id, email, fullName, role, emailVerified}` |

### Reminders

| Method | Path | Body | Response |
|---|---|---|---|
| GET | `/reminders?enabled=&page=&size=&sort=` | — | page of `ReminderResponse` |
| POST | `/reminders` | `{title, notes?, latitude, longitude, radiusMeters, addressLabel?, items?: string[], …alert rule}` | `201` → `ReminderResponse` |
| GET | `/reminders/{id}` | — | `ReminderResponse` |
| PUT | `/reminders/{id}` | `{title, notes?, latitude, longitude, radiusMeters, addressLabel?, …alert rule}` | `ReminderResponse` |
| PATCH | `/reminders/{id}/toggle` | — | `ReminderResponse` (flips `enabled`) |
| DELETE | `/reminders/{id}` | — | `204` (soft delete) |
| POST | `/reminders/{id}/items` | `{content}` | `201` → `ReminderItemResponse` |
| PUT | `/reminders/{id}/items/{itemId}` | `{content?, done?}` | `ReminderItemResponse` |
| DELETE | `/reminders/{id}/items/{itemId}` | — | `204` |

Alert rule (all optional; PUT resets omitted ones to the default):
`triggerOn` (`"ARRIVE"` default, or `"LEAVE"`), `oneTime` (`false`),
`activeDays` (`["MONDAY", …]`, default every day), `activeFrom` / `activeUntil`
(`"HH:mm"`, both or neither; an end before the start runs overnight).
`ReminderResponse` carries the same five fields.

`radiusMeters` must be `50–5000` (mirror with a Zod `.min(50).max(5000)` —
matches the backend's `@ValidRadius` + the DB `CHECK` constraint). A reminder
can hold at most 50 items.

`ReminderResponse`:
```json
{
  "id": "uuid", "title": "string", "notes": "string|null",
  "latitude": 0, "longitude": 0, "radiusMeters": 100, "enabled": true,
  "addressLabel": "string|null",
  "items": [{ "id": "uuid", "content": "string", "done": false, "sortOrder": 0 }],
  "createdAt": "2026-08-08T10:15:00Z", "updatedAt": "2026-08-08T10:15:00Z"
}
```

### Location search (server-side Mapbox proxy)

| Method | Path | Response |
|---|---|---|
| GET | `/locations/search?q=` | `[{label, latitude, longitude}]` |

Use this — not a direct Mapbox geocode call — when the user picks a search
result to attach to a reminder, so the resolved coordinates always come from
the backend's own provider-agnostic path (architecture doc §4a).

### Geofence check (the web-side reconciliation call)

| Method | Path | Body | Response |
|---|---|---|---|

| POST | `/geofence/check` | `{latitude, longitude, reminderId?, timeZone?}` | `[{reminderId, title, items: string[], distanceMeters, triggerOn}]` |

Call this from the browser's `Geolocation.watchPosition()` callback (or a
Periodic Background Sync tick once installed as a PWA). `reminderId` is
optional/informational only — the server always re-evaluates every enabled
reminder for the caller rather than trusting the client's claim. An empty
array back means nothing new triggered (already alerted for this visit, outside
its schedule, or not near anything) — that's the normal case, not an error.
Report positions while away too: leaving is only noticed from a report outside
the radius. Send the IANA `timeZone` so time windows follow the phone's clock.

### Devices (Web Push subscription)

| Method | Path | Body | Response |
|---|---|---|---|
| POST | `/devices` | `{platform: "WEB", pushToken, pushProvider: "WEB_PUSH"}` | `201` → `{id, platform, pushProvider, active, lastSeenAt}` |
| DELETE | `/devices/{id}` | — | `204` |

`pushToken` must be the **JSON-stringified** `PushSubscription` object
returned by `PushManager.subscribe()` (`{endpoint, keys: {p256dh, auth}}`),
not a bare string — the backend's Web Push adapter parses it directly. Fetch
the VAPID public key from your own deployment config (it's an env var on the
backend, `VAPID_PUBLIC_KEY` — expose it to the frontend build, don't hardcode
it) before calling `subscribe()`.

### Notification history

| Method | Path | Response |
|---|---|---|
| GET | `/notifications?page=&size=` | page of `{id, triggerId, deviceId, channel, status, sentAt, deliveredAt}` |

## Service worker responsibilities

- Cache the app shell + last-fetched reminder list (via TanStack Query's
  persistence plugin into IndexedDB) so the map/list view still renders
  read-only offline.
- Handle the `push` event: parse the JSON payload
  (`{title, body: string[], reminderId}`) and call
  `self.registration.showNotification(title, { body: body.join(", "), data: { reminderId } })`.
- On notification click, deep-link to `/reminders/{reminderId}`.

## What the backend deliberately does *not* give you

- No location history endpoint — the backend never persists raw GPS beyond
  computing a trigger (data minimization, architecture doc §12). Don't design
  a "trail on the map" feature against this API.
- No server-side push scheduling beyond a geofence entry — there's no
  "remind me at 5pm" time-based endpoint in this contract.
