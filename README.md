<div align="center">

<img src="docs/images/banner.webp" alt="Pingo: reminders that wait at the right place" width="100%">

<br>

<h3>A reminder that speaks up when you arrive, or when you leave.</h3>

A native Android app that watches with the screen off, and a small server you run yourself.<br>
The phone decides when you have arrived. The app never sends your position anywhere.

<br>

![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-2f4bff?style=flat-square&logo=android&logoColor=white)
![Java 21](https://img.shields.io/badge/Java-21-101b34?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot 3.3](https://img.shields.io/badge/Spring_Boot-3.3-101b34?style=flat-square&logo=springboot&logoColor=white)
![PostgreSQL and PostGIS](https://img.shields.io/badge/PostgreSQL-PostGIS-101b34?style=flat-square&logo=postgresql&logoColor=white)
![Redis 7](https://img.shields.io/badge/Redis-7-101b34?style=flat-square&logo=redis&logoColor=white)
![Installable web app](https://img.shields.io/badge/Web_app-installable-101b34?style=flat-square&logo=pwa&logoColor=white)
![Self-hosted](https://img.shields.io/badge/Self--hosted-your_server-ffc24b?style=flat-square&labelColor=101b34)
![APK about 100 KB](https://img.shields.io/badge/APK-~100_KB-ffc24b?style=flat-square&labelColor=101b34)
![No Google Play Services](https://img.shields.io/badge/Google_Play_Services-not_needed-22c993?style=flat-square&labelColor=101b34)

<!-- Add after the repository exists, with your own OWNER and REPO:
[![Build and deploy](https://github.com/OWNER/REPO/actions/workflows/deploy.yml/badge.svg)](https://github.com/OWNER/REPO/actions/workflows/deploy.yml)
-->

<br>

[**Features**](#features) &nbsp;·&nbsp;
[**Screenshots**](#screenshots) &nbsp;·&nbsp;
[**How it works**](#how-it-works) &nbsp;·&nbsp;
[**Quick start**](#quick-start) &nbsp;·&nbsp;
[**Android app**](#android-app) &nbsp;·&nbsp;
[**Deploy**](#deploy-on-your-server) &nbsp;·&nbsp;
[**Configuration**](#configuration) &nbsp;·&nbsp;
[**API**](#api) &nbsp;·&nbsp;
[**Security**](#privacy-and-security) &nbsp;·&nbsp;
[**FAQ**](#faq)

</div>

<br>

> You walk into the gym and your phone says *"Gym bag? Shoes, towel, water bottle."*<br>
> You fall asleep on the bus and an alarm wakes you at your stop.<br>
> You step into the library and the ringer goes quiet. It comes back when you leave.

## Pingo in 30 seconds

<table>
<tr>
<td width="33%" valign="top"><b>1. Add a place</b><br>Pick a template, tap the map or press <i>Use my location</i>. Choose how close counts.</td>
<td width="33%" valign="top"><b>2. Say what to remember</b><br>A checklist, arrive or leave, the days and hours it applies, once or every time.</td>
<td width="33%" valign="top"><b>3. Put the phone away</b><br>Pingo watches with the screen off. When you get there, or leave, it speaks up.</td>
</tr>
</table>

## Screenshots

<img src="docs/images/stripA.webp" alt="Pingo's Nearby screen with a dial of places, the list of reminders, and the new reminder sheet with templates" width="100%">

<img src="docs/images/stripB.webp" alt="A checklist alert, the wake-me-at-my-stop alarm, and the map with places pinned" width="100%">

<details>
<summary><b>More screens:</b> first launch on Android, dark mode, the guide inside the app</summary>

<br>

<img src="docs/images/stripC.webp" alt="First launch on Android: type your server address, sign in, and allow location, notifications and sensors" width="100%">

<img src="docs/images/stripD.webp" alt="Dark mode on the Nearby screen and the reminder list, and the How to use Pingo guide" width="100%">

</details>

<sub>Demo data. The first-launch screens are the release APK on an Android 14 emulator; the others are the web app in a 390 × 844 window.</sub>

## Features

<table>
<tr>
<td width="33%" valign="top">
<img src="docs/images/icons/arrive.svg" width="40" alt=""><br>
<b>Arrive or leave</b><br>
Ring when you get there, or when you walk away from it: keys, wallet, lunch box. Pick the weekdays and hours, or fire once only.
</td>
<td width="33%" valign="top">
<img src="docs/images/icons/alarm.svg" width="40" alt=""><br>
<b>Wake me at my stop</b><br>
A real alarm screen over the lock screen, with <i>Stop</i> and <i>In 10 min</i>. For the bus, the train or the metro.
</td>
<td width="33%" valign="top">
<img src="docs/images/icons/quiet.svg" width="40" alt=""><br>
<b>Quiet places</b><br>
Walk into the library and the phone goes to vibrate. When you leave, it goes back.
</td>
</tr>
<tr>
<td valign="top">
<img src="docs/images/icons/checklist.svg" width="40" alt=""><br>
<b>Checklists and templates</b><br>
Tick things off in the alert and they stay ticked. Eight one-tap templates: home, shopping, parcel, my stop, library, gym, medicine, airport.
</td>
<td valign="top">
<img src="docs/images/icons/parking.svg" width="40" alt=""><br>
<b>Parking spot</b><br>
Saved by itself when the phone leaves your car's Bluetooth, or with <i>Park here</i>. See the distance and direction back.
</td>
<td valign="top">
<img src="docs/images/icons/share.svg" width="40" alt=""><br>
<b>Share my location</b><br>
Send where you are to WhatsApp, SMS or any app in one tap. Nothing about it goes to your server.
</td>
</tr>
<tr>
<td valign="top">
<img src="docs/images/icons/directions.svg" width="40" alt=""><br>
<b>Directions</b><br>
Every place has a walking route that opens in your maps app.
</td>
<td valign="top">
<img src="docs/images/icons/compass.svg" width="40" alt=""><br>
<b>Nearby dial and map</b><br>
A dial shows the direction and distance of every place, sorted nearest first, and a map pins them on OpenStreetMap.
</td>
<td valign="top">
<img src="docs/images/icons/offline.svg" width="40" alt=""><br>
<b>Works without signal</b><br>
The phone makes the decision, so a tunnel or an empty bar does not stop an alert.
</td>
</tr>
<tr>
<td valign="top">
<img src="docs/images/icons/lock.svg" width="40" alt=""><br>
<b>Lock and hide</b><br>
Lock Pingo with your fingerprint, face or screen lock. Blank its preview in recent apps and block screenshots.
</td>
<td valign="top">
<img src="docs/images/icons/voice.svg" width="40" alt=""><br>
<b>Speaks and vibrates</b><br>
Spoken alerts, vibration patterns and a compass that turns the dial to face the way you walk.
</td>
<td valign="top">
<img src="docs/images/icons/battery.svg" width="40" alt=""><br>
<b>Easy on the battery</b><br>
Reads the position every few seconds near a place and about once a minute far away. Starts again after a reboot.
</td>
</tr>
</table>

Also: dark mode, calmer motion when the phone asks for it, an *About and how to use* page, a Quick Settings tile, home-screen shortcuts (park here, share location, new reminder), and an installable web app for any browser.

## How it works

One rule runs through the whole design: **the phone decides.** The server keeps your accounts and reminders. It does not need to know where you are.

```mermaid
flowchart LR
  subgraph phone["Your phone"]
    direction TB
    ui["Pingo app<br/>your server's web app<br/>in a locked-down view"]
    svc["Watch service<br/>reads GPS<br/>Engine decides"]
    out["Alert, alarm,<br/>quiet mode, parking"]
    svc --> out
  end

  subgraph srv["Your server"]
    direction TB
    proxy["nginx or Caddy<br/>HTTPS"] --> app["Spring Boot<br/>accounts, reminders,<br/>web app"]
    app --> pg[("PostgreSQL<br/>and PostGIS")]
    app --> redis[("Redis<br/>rate limits")]
  end

  browser["Any browser<br/>installable web app"]

  phone <-->|"HTTPS<br/>sign in, sync reminders<br/>no position"| srv
  browser <-->|HTTPS| srv
```

**What happens when you arrive**

```mermaid
sequenceDiagram
  autonumber
  participant You
  participant App as Pingo app (phone)
  participant Server as Your server

  Note over App,Server: Once, and whenever you edit something
  App->>Server: Sign in, load reminders over HTTPS
  Server-->>App: Places, radius, schedule, checklist

  Note over You,App: Later: screen off, maybe no signal
  loop every 4 to 60 seconds, faster the closer you are
    Note over App: Read GPS, measure the distance to every place
  end
  App-->>You: "Before you go: Gym bag" with the checklist, or the alarm
  Note over App,Server: Your position is never sent
```

**How the phone decides**

```mermaid
flowchart TD
  fix(["New position"]) --> acc{{"Accuracy 150 m or better?"}}
  acc -- no --> skip["Ignore it"]
  acc -- yes --> kind{{"Arrive or leave?"}}
  kind -- Arrive --> inside{{"Inside the radius,<br/>not inside before?"}}
  kind -- Leave --> left{{"Beyond radius + buffer,<br/>was inside before?"}}
  inside -- yes --> sched
  left -- yes --> sched
  sched{{"On the schedule?"}} -- yes --> cool{{"Alerted here in the last 30 minutes?"}}
  cool -- no --> fire(["Alert"])
  cool -- yes --> quiet["Stay quiet"]
```

The rules, in plain words:

- A position worse than **150 m** accuracy is ignored.
- **Arrive** fires the first time a position is inside the radius while the reminder is on schedule.
- **Leave** fires the first time a position is clearly outside after one inside. *Clearly* means beyond the radius plus the larger of 25 m or 20 % of it, so GPS jitter at the edge does nothing.
- **Schedule** is a set of weekdays and an optional time window. A window that crosses midnight (22:00 to 06:00) belongs to the day it started on.
- The same place does not alert again for **30 minutes**. One-time reminders switch themselves off after they fire.
- Where you were is forgotten if it is not confirmed for 1 hour (arrive) or 12 hours (leave).
- The server follows the same rules for the browser version, with the same numbers, so an alert comes out the same wherever it is worked out.

**How often the phone looks**

| Situation | Position read every |
|---|---|
| No places yet, or none close | up to 60 s |
| Heading toward a place | shorter the sooner you could arrive, down to 4 s |
| Already inside a place | 15 s (only leaving needs noticing) |
| Pingo open on screen | 4 s at most |

## Quick start

### Try it on your computer

Needs Docker and JDK 21.

```bash
git clone https://github.com/nitesh-narwal/pingo.git
cd pingo
docker compose up -d          # PostgreSQL with PostGIS on 5432, Redis on 6379
./mvnw spring-boot:run        # the dev profile is the default
```

Open <http://localhost:8080> and create an account. Flyway builds the database on the first start.

> [!WARNING]
> The `dev` profile and `docker-compose.yml` are for your own computer. Never run them on a public server: see [Deploy on your server](#deploy-on-your-server).

A phone on the same Wi-Fi can use it too: install the app (next step) and type `http://<your-computer-ip>:8080`. The app allows plain `http://` only for private network addresses.

### Install the Android app

1. Download `pingo.apk` from the [latest release](../../releases/latest), or [build it yourself](#build-the-apk). It is about 100 KB.
2. Open it. Android asks to allow **Install unknown apps** for the app that opened it. Allow, then **Install**.
3. Open Pingo, type your server address (`https://pingo.example.com`) and **Connect**. Create an account.
4. Tap **Allow** on the first screen. Pingo asks for location (choose *While using the app*, then *Allow all the time*), notifications and *run without limits*. These make the screen-off watching work.

### Run your own server

```bash
scripts/make_env.sh pingo.example.com                     # writes .env with random secrets
docker compose -f docker-compose.prod.yml up -d --build   # Caddy gets the HTTPS certificate by itself
python3 scripts/smoke_test.py https://pingo.example.com   # end-to-end check
```

Needs ports 80 and 443 open and a domain that points at the server. Already have nginx and want GitHub Actions to deploy? Use the [deploy guide](./deploy/README.md) instead.

## Android app

A native app for Android 8.0 and newer (`minSdk 26`, `targetSdk 34`). It shows your server's web app and does the watching itself, so there is one place to change things and alerts keep working with the screen off.

It is written in plain Java with **no libraries at all**: no AndroidX, no Google Play Services, no Firebase, no analytics. That is why the release APK is about 100 KB.

### What it does on its own

- Watches your places in the background with a foreground service (the *Pingo is watching* notification) and a Quick Settings tile. Shows the distance and time to the nearest place in that notification.
- Decides on the phone when you arrive or leave, so alerts need no network.
- **Wake me at my stop:** an alarm screen over the lock screen, with *Stop alarm* and *In 10 min*.
- **Quiet places:** the phone goes to vibrate and back again when you leave.
- **Parking spot** from your car's Bluetooth, **compass** for the dial, **spoken alerts**.
- Restarts watching after a reboot.
- Home-screen shortcuts: park here, share location, new reminder.

### What it asks for, and why

| Permission | Why |
|---|---|
| Location, including *Allow all the time* | Know when you arrive or leave with the screen off |
| Foreground service (location) | Keep the watcher alive and show that it is running |
| Notifications | The alert, the checklist and the *watching* notice |
| Full-screen intent | Show the alarm screen over the lock screen |
| Ignore battery optimizations | Stop the phone putting the watcher to sleep |
| Run at boot | Start watching again after a restart |
| Bluetooth (connect) | See your car disconnect, to save the parking spot |
| Vibrate | Alert patterns and quiet mode |
| Internet and network state | Reach your server |

The compass and spoken alerts need no permission.

### Build the APK

Needs JDK 17 or newer and the Android SDK (platform 34 and build-tools 34.0.0).

```bash
export ANDROID_HOME=$HOME/Android/Sdk
cd android
./build-apk.sh                              # the app asks for your server address on first launch
./build-apk.sh https://pingo.example.com    # or build the address in
# -> android/dist/pingo.apk
```

The first run makes a signing key in `android/keystore/`. It is never committed.

> [!IMPORTANT]
> Back up `android/keystore/`. An update only installs over the old app if it is signed with the same key.

Run the app's unit tests with `cd android && ./gradlew test`.

### Use it in a browser instead

Open `https://your.domain` in Chrome on the phone, then menu, **Add to Home screen**. Chrome needs HTTPS for location, notifications and install.

> [!NOTE]
> A web page cannot track location in the background. In a browser, alerts fire only while Pingo is open on screen (*Keep screen on* is there for that). Use the Android app for screen-off alerts.

## Using Pingo

1. **Add a place.** Tap **+** and pick a template or type a title. Tap *Use my location*, or tap the map, then choose how close counts (50 m to 5 km).
2. **Choose when.** On arrive or on leave. Pick days and hours if it only matters then, or make it a one-time reminder.
3. **Add a checklist.** Keys, wallet, milk. Tick things off in the alert and they stay ticked.
4. **Let it watch.** The Android app watches by itself, also with the screen off. In a browser, tap *Start watching* and keep the page open.

The templates:

| Template | When | Starts with |
|---|---|---|
| Leaving home | leave | Keys, Wallet, Phone charger, ID card |
| Shopping list | arrive | Milk, Bread, Eggs |
| Pick up parcel | arrive, once | nothing |
| My stop | arrive, once, **alarm** | nothing |
| Library | arrive, **quiet** | nothing |
| Gym bag | leave | Shoes, Towel, Water bottle, Headphones |
| Take your medicine | arrive | nothing |
| Airport check-in | arrive | Passport, Boarding pass, Power bank |

## Deploy on your server

Pingo runs on a small machine. An Oracle Cloud free-tier VM is enough.

| Path | Pick it when | Guide |
|---|---|---|
| **Docker and Caddy** | A fresh server with a domain. Caddy gets the certificate by itself. | [Run your own server](#run-your-own-server) |
| **nginx and GitHub Actions** | The server already runs nginx, and you want every push to `main` to build an image and update the server. It builds for x86, so the server must be x86. | [`deploy/README.md`](./deploy/README.md) |

```mermaid
flowchart LR
  push["Push to main"] --> mvn["GitHub Actions<br/>mvn package"]
  mvn --> build["docker build<br/>push to Docker Hub"]
  build --> ssh["SSH to your server<br/>docker pull, stop,<br/>docker run"]
  ssh --> run["Pingo on :8090<br/>behind nginx"]
```

In the Caddy setup the app, PostgreSQL with PostGIS and Redis run from one compose file, and the Caddy container faces the internet. In the GitHub Actions setup the app runs from a Docker Hub image with `docker run --env-file`, Pingo's own database and Redis run from `deploy/docker-compose.yml`, and nginx on the host proxies to the app on port 8090.

Everyday commands, with the Caddy setup (the deploy guide has the ones for the GitHub Actions setup):

```bash
docker compose -f docker-compose.prod.yml logs -f app                                   # logs
docker compose -f docker-compose.prod.yml exec -T postgres pg_dump -U pingo pingo > backup.sql   # backup
```

> [!IMPORTANT]
> **Close sign-up once your own accounts exist** by setting `REGISTRATION_OPEN=false` in `.env`, then deploy again. Until then anyone who knows the address can register. Keep `.env` private.

## Configuration

None of this is needed to start in `dev`. A real server needs a database password (`DB_PASSWORD`), the login key pair (`JWT_PRIVATE_KEY` and `JWT_PUBLIC_KEY`) and your domain (`DOMAIN`, or `CORS_ALLOWED_ORIGINS` in the GitHub Actions setup). [`.env.example`](./.env.example) lists them with the optional ones and how to make each. Do not write `.env` by hand: `scripts/make_env.sh` (Caddy setup) or `deploy/setup.sh` (GitHub Actions setup) writes it with random secrets.

<details>
<summary><b>All environment variables</b></summary>

<br>

| Variable | Default | Purpose |
|---|---|---|
| `JWT_PRIVATE_KEY` / `JWT_PUBLIC_KEY` | made at startup | PKCS8 and X509 PEM, base64 body only (RS256). Without them tokens stop working on restart, so set them on a server. Generate: `openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 \| openssl pkcs8 -topk8 -nocrypt` |
| `COOKIE_SECURE` | `true` (`false` in `dev`) | Session cookies need HTTPS when true |
| `REGISTRATION_OPEN` | `true` | `false` closes sign-up |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | local Postgres, `pingo` | Database. The server needs the PostGIS extension |
| `DB_POOL_SIZE` | `10` | Connection pool size |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | `localhost`, `6379`, empty | Redis |
| `AUTH_RATE_LIMIT` | `5` | Sign-in and sign-up tries per minute per address |
| `API_RATE_LIMIT` | `100` | Other API calls per minute per address |
| `GEOCODER` | `auto` | Address search: `auto` (Mapbox if a token is set, else OpenStreetMap Nominatim), `mapbox` or `osm` |
| `GEOCODER_OSM_URL` / `GEOCODER_USER_AGENT` | public Nominatim | Your own Nominatim, and the name sent to it. Searches typed in the app go to this service |
| `MAPBOX_ACCESS_TOKEN` | empty | Server-side address search through Mapbox |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated origins, for a separate web client |
| `VAPID_PUBLIC_KEY` / `VAPID_PRIVATE_KEY` / `VAPID_SUBJECT` | empty | Web Push. Generate with `npx web-push generate-vapid-keys` |
| `GEOFENCE_DEDUP_COOLDOWN_MINUTES` | `30` | The browser check will not repeat an alert inside this time |
| `SOFT_DELETE_RETENTION_DAYS` | `90` | How long deleted reminders are kept before they are purged |
| `SPRING_PROFILES_ACTIVE` | `dev` | `prod` on a server |
| `FORWARD_HEADERS_STRATEGY` | `none` (`native` in `prod`) | Trust `X-Forwarded-*` only behind your own proxy |
| `PORT` | `8080` | HTTP port |

The full list is in [`application.yml`](./src/main/resources/application.yml).

</details>

## API

Every route lives under `/api/v1`. Send the access token as `Authorization: Bearer <token>`.

<details>
<summary><b>All endpoints</b></summary>

<br>

| Method | Path | What it does |
|---|---|---|
| `POST` | `/auth/register` | Create an account (`email`, `password` of 8 to 100 characters, `fullName`) |
| `POST` | `/auth/login` | Sign in. Returns `accessToken` and sets the refresh cookie |
| `POST` | `/auth/refresh` | New access token. Needs the cookie and the CSRF header |
| `POST` | `/auth/logout` | End the session |
| `GET` | `/users/me` | Your profile |
| `PUT` | `/users/me/password` | Change password |
| `DELETE` | `/users/me` | Delete your account and its data (needs your password) |
| `GET` `POST` | `/reminders` | List, create |
| `GET` `PUT` `DELETE` | `/reminders/{id}` | Read, change, delete one |
| `PATCH` | `/reminders/{id}/toggle` | Switch on or off |
| `POST` | `/reminders/{id}/items` | Add a checklist item |
| `PUT` `DELETE` | `/reminders/{id}/items/{itemId}` | Change or remove an item |
| `GET` | `/locations/search?q=` | Address search |
| `POST` | `/geofence/check` | Browser version only: is this position at a reminder? The Android app decides on the phone |
| `POST` `DELETE` | `/devices`, `/devices/{id}` | Register or remove a device for push |
| `GET` | `/notifications` | Delivery and trigger history, paged |
| `GET` | `/config` | What the server allows (sign-up open, address search on) |
| `GET` | `/actuator/health` | Health check (not under `/api/v1`) |

A reminder takes `title`, `notes`, `latitude`, `longitude`, `radiusMeters` (50 to 5000), `addressLabel`, `items`, `triggerOn` (`ARRIVE` or `LEAVE`), `oneTime`, `activeDays`, `activeFrom`, `activeUntil`, `alarm` and `quiet`.

```bash
curl -s -X POST https://pingo.example.com/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"you@example.com","password":"your-password"}'
```

Interactive docs exist only in the `dev` profile, at <http://localhost:8080/api/v1/docs>. A server on the internet does not publish them.

</details>

## Privacy and security

**Where your position goes**

| Where | What happens to your position |
|---|---|
| **Android app** | Read on the phone, compared on the phone, never sent. Parking and sharing stay on the phone too. |
| **Browser version** | Sent to *your own* server to check against your reminders. The server keeps no position history: a trigger row holds only the distance and the time. |

**What protects the rest**

| Area | What Pingo does |
|---|---|
| Passwords | Argon2id (64 MiB, 3 passes) |
| Sessions | Access token for 15 minutes (JWT, RS256). Refresh token for 30 days, replaced on every use. Reusing an old one revokes the newer token |
| Refresh cookie | `HttpOnly`, `SameSite=Strict`, `Secure`, plus a CSRF double-submit check |
| Abuse | Redis rate limits per client address: 5 sign-in or sign-up tries and 100 API calls per minute |
| Browser | Strict CSP (`default-src 'self'`, map tiles from OpenStreetMap only), `X-Frame-Options: DENY`, `nosniff`, Permissions-Policy, HSTS over HTTPS |
| Your data | Every query is scoped to the signed-in account |
| Account deletion | In Settings, or `DELETE /users/me`. Needs your password. The smoke test checks the data is gone |
| Sign-up | Can be closed with `REGISTRATION_OPEN=false` |
| API docs | Off in `prod` |

**What protects the Android app**

- `https://` only for servers on the internet. Plain `http://` only for `localhost`, `10.x`, `172.16-31.x`, `192.168.x` and `.local`.
- The web view can only reach your server. Other links open in the browser. Web content has no file or geolocation access.
- Release builds are not debuggable. Backups and phone-to-phone transfer are off, so your session and places stay on this phone.
- Optional app lock and *Hide in recent apps* (blank preview, no screenshots), both under Settings, Privacy.
- The alarm screen is a separate native screen that only the app's own notification can open, so the web app is never shown over a locked phone.
- The signing key stays on your computer.

Found a vulnerability? Please do not post it in a public issue. Contact [Nitesh](https://github.com/nitesh-narwal) through GitHub instead.

## Under the hood

**Stack**

| Layer | Choice |
|---|---|
| Android | Java, no libraries, `minSdk 26`, `targetSdk 34`, Gradle 8.9 and AGP 8.7.3, release APK signed with a v2 signature |
| Web app | Plain HTML, CSS and JS in `src/main/resources/static`. No build step. Leaflet and OpenStreetMap tiles, Overpass font, Phosphor icons, a service worker for offline and install |
| Server | Java 21, Spring Boot 3.3.13, Spring Modulith 1.2.13 (module boundaries are checked in the build) |
| Security | Spring Security, JWT with RS256, Argon2id |
| Data | PostgreSQL and PostGIS (`GEOGRAPHY` columns, proximity queries), Flyway migrations V1 to V5 |
| Cache | Redis 7, for rate-limit counters and alert de-duplication locks only. Nothing in it is worth keeping |
| Delivery | Docker, Caddy or nginx, GitHub Actions to Docker Hub |

**Modules** (one package per module under `me.niteshh.locationtracker`, each split into `domain`, `application`, `infrastructure` and `interfaces`)

| Module | Owns |
|---|---|
| `shared` | Audit base entities, error handling, JWT and security setup, rate limiting, `@ValidRadius` |
| `identity` | Register, login, refresh with rotation and reuse detection, logout, users |
| `device` | Device and push-token registration |
| `reminder` | Reminders, checklists, the PostGIS proximity query, address search |
| `geofence` | The browser check, the Redis de-duplication lock, trigger records |
| `notification` | Web Push (VAPID) delivery. FCM is a stub |

**Where things are**

```text
.
├── android/                     Native Android app and build-apk.sh
│   └── app/src/main/java/me/niteshh/pingo/   Engine, WatchService, AlarmActivity, Net, Eta ...
├── src/main/java/me/niteshh/locationtracker/ The Spring Boot modules
├── src/main/resources/
│   ├── static/                  The web app (also what the Android app shows)
│   └── db/migration/            Flyway V1 to V5
├── deploy/                      Setup script, database and Redis compose file, nginx site and guide for the GitHub Actions deploy
├── scripts/                     make_env.sh and smoke_test.py
├── docs/images/                 Pictures used in this README
├── docker-compose.yml           Local database and Redis
├── docker-compose.prod.yml      Whole stack with Caddy
├── .env.example                 Every value .env can hold, which are required, how to make them
├── pingo-architecture.md        The design document (20 sections)
└── ANDROID-MIGRATION.md         Notes on how the Android app was built
```

Two choices differ from the files this project started from, on purpose. Persistence moved from MongoDB to **PostgreSQL with PostGIS**, because the design is built around `ST_DWithin` proximity queries and relational integrity. Spring Boot moved from `4.1.0` to **3.3.13**, which the design document's own technology table names (Boot 3.x).

## Testing

```bash
docker compose up -d                                  # the context test needs the database
./mvnw test                                           # 22 server tests, including module boundaries
python3 scripts/smoke_test.py http://localhost:8080   # 68 end-to-end checks against a running app
cd android && ./gradlew test                          # 36 Android unit tests
```

- `ModularityTests` runs Spring Modulith's `ApplicationModules.verify()`. The build fails if one module reaches into another's internals.
- The Android tests cover the arrive and leave rules (25), the time estimate (6) and the server address rules (5).
- The smoke test signs up a throwaway account and runs the API end to end: sign-in, token refresh and replay, reminders and checklists, the arrive and leave rules, schedules, password change and account deletion. It cleans up after itself.

## FAQ

<details>
<summary><b>Does my server see where I am?</b></summary>

<br>

Not from the Android app. It reads the position and decides on the phone. In a browser, the page sends the position to your own server to check it, and the server does not keep it.

</details>

<details>
<summary><b>Does it work with the screen off?</b></summary>

<br>

In the Android app, yes. In a browser, no: a web page cannot track location in the background.

</details>

<details>
<summary><b>Does it work without internet?</b></summary>

<br>

Alerts do, once your reminders have reached the phone. Adding or changing a reminder needs your server.

</details>

<details>
<summary><b>Does it need Google Play Services, Firebase or an account with a company?</b></summary>

<br>

No. The app has no libraries. Your account lives on your own server.

</details>

<details>
<summary><b>Why is there no Google Play listing?</b></summary>

<br>

Pingo is self-hosted. You get the APK from the release page, or build and sign your own with `android/build-apk.sh`.

</details>

<details>
<summary><b>How do I update the app?</b></summary>

<br>

Build it again and install over the old one. It must be signed with the same key (`android/keystore/`), or Android refuses. Changes to the server need no new APK.

</details>

<details>
<summary><b>How do I stop strangers from signing up?</b></summary>

<br>

Create your accounts, then set `REGISTRATION_OPEN=false` in `.env`. Then deploy again: re-run the GitHub Actions workflow, or run `docker compose -f docker-compose.prod.yml up -d` in the Caddy setup.

</details>

<details>
<summary><b>Does it run on an iPhone?</b></summary>

<br>

There is no iOS app. The web version works in the browser, with the same limit: alerts fire only while the page is open. It has not been tested on iOS.

</details>

<details>
<summary><b>Will it drain my battery?</b></summary>

<br>

It reads the position rarely when you are far from every place and more often as you get close (see [how often the phone looks](#how-it-works)). Some phone makers stop background apps aggressively: if alerts stop, allow Pingo to run without limits in the phone's battery settings.

</details>

<details>
<summary><b>Where is my data, and how do I back it up?</b></summary>

<br>

In PostgreSQL on your server. Back it up with `pg_dump`, as shown in [Deploy on your server](#deploy-on-your-server) and in [`deploy/README.md`](./deploy/README.md).

</details>

<details>
<summary><b>Can I use my own address search?</b></summary>

<br>

Yes. Set `GEOCODER_OSM_URL` to your own Nominatim, or `GEOCODER=mapbox` with a `MAPBOX_ACCESS_TOKEN`. Anything typed into the search box goes to that service.

</details>

## Known limits

- **Browser version:** background tracking is not possible on the web.
- **Tested on:** an Android 14 emulator, the unit tests and a browser. Real phone GPS and the battery rules of individual phone makers have not been tried.
- **Web Push and Mapbox** have not been tried against the real services. The bundled web app does not subscribe to Web Push (it raises notifications itself while open). FCM is a stub.
- **Spring Boot 3.3** no longer gets upstream fixes. Plan a move to a supported line.
- **Domain entities are JPA entities.** The design asks for a framework-free domain layer. This build trades that for about half the code.
- **Presence** (inside or outside) is kept per reminder, not per device, so two phones on one account share it.
- **Rate limiting** is a small Redis fixed-window counter per client address, not a token bucket per user. A fixed window has edge effects at the window boundary.
- **No reconciliation sweep** for missed triggers. The design promises one and also promises that raw positions are never kept. Without stored positions there is nothing to sweep, so only the purge of soft-deleted rows and expired refresh tokens run.
- **CSRF** on `/auth/refresh` is a hand-written double-submit cookie check, not Spring's CSRF machinery.
- **JWT key:** without `JWT_PRIVATE_KEY` and `JWT_PUBLIC_KEY` a key is made at startup. Fine for one local run, never for a server.

## Credits and author

<div align="center">

<img src="src/main/resources/static/icons/icon-192.png" width="72" alt="Pingo icon">

**Made by [Nitesh](https://github.com/nitesh-narwal).**
Questions, ideas or a bug: open an issue, or say hello on GitHub.
The app has the same page under Settings, **About and how to use**.

</div>

Map data © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors, drawn with [Leaflet](https://leafletjs.com). Photos from [Unsplash](https://unsplash.com) (credits in [`CREDITS.txt`](./src/main/resources/static/img/CREDITS.txt)). Icons by [Phosphor](https://phosphoricons.com). Font: Overpass ([`OFL.txt`](./src/main/resources/static/fonts/OFL.txt)). Built with Spring, PostgreSQL, PostGIS, Redis and Flyway.

More reading: [`pingo-architecture.md`](./pingo-architecture.md) (the design), [`ANDROID-MIGRATION.md`](./ANDROID-MIGRATION.md) (how the Android app was built), [`deploy/README.md`](./deploy/README.md) (deploying) and [`pingo-web/README.md`](./pingo-web/README.md) (a larger React client that has not been built).
