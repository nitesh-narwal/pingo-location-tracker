# Pingo — Location-Based Shopping & Task Reminder Platform
## Production Architecture Document

| | |
|---|---|
| **Document type** | System Architecture Specification |
| **Version** | 1.0 (Draft) |
| **Prepared for** | Pingo engineering team (startup / early-scale, path to Android) |
| **Architecture style** | Modular Monolith (Clean/Hexagonal, DDD-inspired) |
| **Target scale** | 0 – ~50k users, single-region, path to horizontal scale |

---

### Table of Contents
1. Executive Summary
2. High-Level Architecture Diagram
3. Monolith Module Breakdown
4. Frontend Architecture
5. Backend Architecture
6. Database Schema
7. Authentication & Authorization Flow
8. Location & Proximity Detection Strategy
9. Notification / Alarm Strategy
10. API Design
11. Data Flow — Geofence Entry
12. Security Considerations
13. Scalability Considerations (Staying a Monolith)
14. Offline / Mobile-Readiness
15. Deployment Architecture
16. Monitoring & Observability
17. Recommended Folder Structure
18. Future Migration Path to Android
19. Future Migration Path to Microservices
20. Tradeoffs and Final Recommendation

---

## 1. Executive Summary

Pingo is a location-based reminder application: users pin locations on a map, attach a checklist to each ("Buy milk, eggs, bread"), set a trigger radius, and get alerted when they physically approach that point. The two hardest engineering problems are not CRUD — they are **reliable proximity detection across web and mobile**, and **notification delivery without duplicates**. The architecture below is built around solving those two problems well, while keeping the rest of the system boring, conventional, and cheap to run.

The system is built as a **single deployable modular monolith**, not microservices. At current and near-future scale (thousands to low hundreds-of-thousands of users), microservices add operational cost (multiple deployments, network calls, distributed transactions, service discovery) without a corresponding benefit. Instead, the monolith is internally partitioned into DDD-style modules with enforced boundaries, so that if the product later needs to scale a specific capability (e.g., the Notification module under heavy push volume) independently, that module can be **extracted with minimal rework** because it never leaked implementation details across module lines to begin with.

### Technology Decision Summary

| Layer | Choice | Why (short version) |
|---|---|---|
| Frontend | React 18 + TypeScript + Vite, packaged as a PWA | Largest talent pool, best map-library support, PWA gives installable/offline behavior on web today and the component/data-layer patterns port conceptually to Android later |
| Map provider | Mapbox GL JS (primary), OpenStreetMap tiles as a cost-fallback | Vector tiles, first-class geocoding/search API, and — critically — a matching **native Android SDK**, so map logic concepts transfer directly |
| Backend | Java 21 + Spring Boot 3 (modular monolith via Spring Modulith) | Mature enterprise patterns out of the box (Security, Validation, Data JPA, Actuator, Scheduling), strong geospatial support (Hibernate Spatial/PostGIS), and Spring Modulith gives *compile-time enforced* module boundaries — this single feature is why it beats a "just be disciplined" approach in Node |
| Database | PostgreSQL 16 + PostGIS extension | Relational integrity for the domain model, and PostGIS gives indexed, correct radius/proximity queries (`ST_DWithin`) instead of hand-rolled haversine math in application code |
| Cache / ephemeral store | Redis | Session/refresh-token bookkeeping, rate limiting counters, notification dedup locks |
| Auth | JWT access token + rotating refresh token, stateless resource server | Works identically for a browser and a future native Android client — no server-side session affinity needed, so the app stays horizontally scalable |
| Notifications | Web Push (VAPID) today, Firebase Cloud Messaging (FCM) for Android later, behind one internal abstraction | Two delivery channels, one domain concept ("Device") |
| Deployment | Single Docker image, managed Postgres + Redis, container platform (Fargate/Cloud Run/Railway depending on budget) | One artifact to build, test, and roll back — appropriate for a small team |

**Guiding principle for every decision in this document:** prioritize *correctness of the proximity/notification pipeline* and *operational simplicity* over architectural sophistication. Enterprise patterns (DTOs, repository pattern, audit fields, soft delete, versioned APIs) are included because they pay for themselves even in a small monolith — they cost little and they're exactly what makes the later Android and microservices migrations painless.

---

## 2. High-Level Architecture Diagram

```mermaid
graph TB
    subgraph Clients["Client Layer"]
        WEB["Web SPA (React PWA)"]
        AND["Future: Android App<br/>(Kotlin, Retrofit)"]
    end

    subgraph Edge["Edge"]
        CDN["CDN<br/>(static SPA assets)"]
        LB["Load Balancer / Reverse Proxy<br/>(TLS termination, rate limiting)"]
    end

    subgraph Monolith["Pingo Backend Monolith (Spring Boot)"]
        direction TB
        API["REST API Layer<br/>/api/v1 (versioned, OpenAPI documented)"]
        subgraph Modules["Modules (Spring Modulith)"]
            IDN["Identity & Access"]
            REM["Reminder & Location"]
            GEO["Geofence Engine"]
            NOT["Notification"]
            DEV["Device & Sync"]
            SHR["Shared Kernel<br/>(audit, exceptions, validation)"]
        end
        EVT["Internal Event Bus<br/>(Spring ApplicationEvents)"]
    end

    subgraph Data["Data Layer"]
        PG[("PostgreSQL + PostGIS")]
        RD[("Redis<br/>cache / rate limit / dedup")]
    end

    subgraph External["External Services"]
        MAP["Map Provider API<br/>(Mapbox: geocode, search, tiles)"]
        WP["Web Push Service<br/>(VAPID)"]
        FCM["Firebase Cloud Messaging<br/>(future Android)"]
    end

    WEB -->|static assets| CDN
    WEB -->|HTTPS/JSON| LB
    AND -.->|HTTPS/JSON, future| LB
    LB --> API
    API --> IDN & REM & GEO & NOT & DEV
    IDN & REM & GEO & NOT & DEV --> SHR
    REM -->|domain event: ReminderCreated| EVT
    GEO -->|domain event: GeofenceTriggered| EVT
    EVT --> NOT
    IDN --> PG
    REM --> PG
    GEO --> PG
    NOT --> PG
    DEV --> PG
    IDN --> RD
    GEO --> RD
    NOT --> RD
    REM -->|search / geocode| MAP
    WEB -->|map render| MAP
    NOT --> WP
    NOT -.->|future| FCM
```

**Reading the diagram:** everything inside "Pingo Backend Monolith" is **one process, one deployable**. The module boxes are internal package boundaries enforced at compile time (Section 3), not network boundaries. The only network hops are: Client ↔ Monolith, Monolith ↔ Postgres/Redis, and Monolith ↔ external map/push providers.

---

## 3. Monolith Module Breakdown

Each module is a top-level Java package (`com.pingo.identity`, `com.pingo.reminder`, …). Spring Modulith verifies at build time that modules only communicate through explicitly exposed interfaces or published domain events — a module cannot reach into another module's internal package (e.g., `reminder.internal.ReminderRepository`) from outside. This is what makes future extraction realistic instead of aspirational.

| Module | Responsibility | Owns (DB tables) | Publishes Events | Depends On |
|---|---|---|---|---|
| **Identity & Access** | Registration, login, password hashing, JWT issuance, refresh token rotation, logout, RBAC | `users`, `refresh_tokens` | `UserRegistered`, `UserLoggedIn` | Shared Kernel |
| **Reminder & Location** | CRUD for reminders and their item checklists; enable/disable; search/geocode coordination | `reminders`, `reminder_items` | `ReminderCreated`, `ReminderUpdated`, `ReminderDeleted`, `ReminderToggled` | Identity (owner reference), Shared Kernel |
| **Geofence Engine** | Proximity computation (server-side authoritative check), enter/exit state tracking, dedup logic | `reminder_triggers` | `GeofenceEntered` | Reminder & Location (read-only), Shared Kernel |
| **Notification** | Channel-agnostic delivery (Web Push / FCM), delivery logging, retry | `notification_deliveries` | `NotificationSent`, `NotificationFailed` | Device & Sync, Geofence Engine (event consumer) |
| **Device & Sync** | Device/push-token registration, per-platform metadata, future delta-sync endpoint for Android | `devices` | `DeviceRegistered` | Identity |
| **Shared Kernel** | Base entities (audit fields, soft delete), global exception types, common DTOs, validation utilities, security context helpers | — (no tables) | — | Nothing (leaf) |

**Why this split, specifically:** the Geofence Engine and Notification modules are deliberately separated from Reminder & Location even though today they're small. Proximity computation and push delivery are the two subsystems most likely to need independent scaling or independent iteration speed later (e.g., swapping in a background job runner, or a message queue) — see Section 19. Keeping them decoupled *now*, communicating only via domain events, means that separation costs nothing today and saves a rewrite later.

---

## 4. Frontend Architecture

**Stack:** React 18 + TypeScript, built with Vite, packaged as an installable Progressive Web App.

| Concern | Choice | Rationale |
|---|---|---|
| Framework | React 18 + TypeScript | Largest ecosystem for map libraries, form libraries, and PWA tooling; TypeScript catches contract mismatches with the backend DTOs at compile time |
| Build tool | Vite | Fast dev server, first-class PWA plugin (`vite-plugin-pwa`) |
| Routing | React Router v6 | Standard, sufficient for a focused app (auth, map/dashboard, reminder detail, settings) |
| Server-state / data fetching | TanStack Query (React Query) | Handles caching, retries, background refetch, and optimistic updates for reminder CRUD — this exact caching mental model is what you'll reach for again in Android (via a repository + cache layer), so the pattern transfers even though the code doesn't |
| Client/UI state | Zustand | Small, unopinionated store for map viewport, active filters, UI flags — avoids Redux boilerplate for a team this size |
| Forms & validation | React Hook Form + Zod | Zod schemas can mirror backend Bean Validation rules (e.g., radius must be one of 100/500/1000m, or 50–5000m range), giving client-side validation that matches server-side truth |
| Styling/components | Tailwind CSS + shadcn/ui | Fast to build a clean, consistent UI without a heavy design system dependency |
| Map | Mapbox GL JS via `react-map-gl` | Vector tiles (smooth pan/zoom), built-in geocoding/search widget, draggable markers with radius-circle overlays, and a **matching native Android SDK** — see Section 4a |
| API client | Auto-generated from the backend's OpenAPI spec (`openapi-typescript`) | Single source of truth: backend DTOs generate the frontend types, eliminating an entire class of "field renamed on backend, frontend silently breaks" bugs |
| Auth handling | Access token held in memory (JS variable, not localStorage); refresh token in an httpOnly, Secure, SameSite=Strict cookie | Avoids XSS-based token theft (see Section 12) |
| Offline/installable | Service worker (Workbox via `vite-plugin-pwa`) caching the app shell + last-fetched reminder list in IndexedDB; Web Push subscription for notifications | Makes the web app installable on Android/desktop today and gives a UX preview of what the native app will feel like |

### 4a. Why Mapbox over Google Maps / pure OpenStreetMap

| Option | Pros | Cons | Verdict |
|---|---|---|---|
| **Google Maps** | Best-in-class geocoding accuracy, universally familiar UI | Most expensive at scale, stricter ToS on caching/storing location data | Good choice if budget allows and India/Gulf-market address accuracy is critical — viable alternative |
| **Mapbox GL JS** | Generous free tier (50k map loads/mo), vector tiles, built-in geocoding+search, first-party Android/iOS SDKs with a **consistent API surface** | Slightly less exhaustive address data in some regions than Google | **Recommended** — the Android SDK parity is the deciding factor for this specific project, since a smooth mobile port is a stated requirement |
| **OpenStreetMap + Leaflet** | Free, no vendor lock-in, no API key/billing risk | Geocoding/search needs a separate self-hosted or third-party service (Nominatim), rougher UX polish, no unified mobile SDK story | Good fallback for a zero-budget student build; swap-in is straightforward since map rendering is isolated behind a thin `MapProvider` abstraction in the frontend |

**Integration pattern:** the frontend never talks to Mapbox directly for anything that touches business data. Map *rendering* (tiles) and *search-as-you-type* geocoding call Mapbox directly from the browser using a public, domain-restricted token. But **saving a reminder always goes through the backend**, which stores the resolved lat/lng — the backend is provider-agnostic and never depends on Mapbox being reachable to serve reminder data.

---

## 5. Backend Architecture

**Stack:** Java 21, Spring Boot 3.x, Spring Modulith, Spring Data JPA (Hibernate Spatial), Spring Security (OAuth2 Resource Server mode for JWT), Redis (Lettuce client), Flyway for migrations, springdoc-openapi for API docs.

### 5.1 Layering per module (Hexagonal / Clean Architecture)

Each module is internally organized in four layers, dependency pointing inward:

```
┌─────────────────────────────────────────────────────┐
│ interfaces/        REST controllers, request/response │
│                     DTOs, mappers, exception→HTTP map  │
├─────────────────────────────────────────────────────┤
│ application/        Use-case services (orchestration), │
│                     command/query objects, ports        │
│                     (interfaces the domain needs)       │
├─────────────────────────────────────────────────────┤
│ domain/             Entities, value objects, domain      │
│                     services, domain events, business    │
│                     rules — no framework dependencies    │
├─────────────────────────────────────────────────────┤
│ infrastructure/     JPA repository impls, external        │
│                     adapters (map provider client,         │
│                     push provider client), config          │
└─────────────────────────────────────────────────────┘
```

The `domain/` layer has **zero** Spring/JPA imports — entities are plain objects; persistence mapping lives in `infrastructure/`. This is what makes the domain logic (e.g., "is this radius value valid," "has this reminder already fired within its cooldown window") unit-testable in milliseconds with no Spring context, and portable if the module is later extracted into its own service.

### 5.2 Cross-cutting concerns

| Concern | Implementation |
|---|---|
| **Validation** | Jakarta Bean Validation annotations on request DTOs (`@NotBlank`, `@DecimalMin/@Max` on lat/lng, `@Positive` + custom `@ValidRadius` on radius); validated at the controller boundary before any service logic runs |
| **Exception handling** | Global `@RestControllerAdvice` maps domain exceptions (`ReminderNotFoundException`, `DuplicateEmailException`, `InvalidRadiusException`, `RefreshTokenReuseDetectedException`) to a standard error envelope: `{ timestamp, status, error, message, path, traceId }` |
| **Logging** | Structured JSON logs (Logback + `logstash-logback-encoder`); every request tagged with a correlation/trace ID (MDC, propagated via a servlet filter); passwords/tokens explicitly excluded from any log statement |
| **Audit fields** | `created_at`, `updated_at`, `created_by`, `updated_by` auto-populated via Spring Data JPA Auditing (`@CreatedDate`, `@LastModifiedDate`, `@CreatedBy` backed by an `AuditorAware` bean reading the current user from the security context) |
| **Soft delete** | `deleted_at` nullable timestamp on `users`, `reminders`, `reminder_items`; Hibernate `@SQLRestriction("deleted_at is null")` transparently filters deleted rows from normal queries; a scheduled job hard-purges soft-deleted rows past a retention window (e.g., 90 days) for storage hygiene / privacy compliance |
| **Caching** | Spring Cache abstraction backed by Redis: per-user reminder list cached on read, evicted on any write to that user's reminders |
| **Rate limiting** | Bucket4j + Redis (distributed counter, so it works correctly across multiple app instances): tighter limits on `/auth/*` (e.g., 5/min per IP) than general API (e.g., 100/min per user) |
| **API versioning** | URI-based: `/api/v1/...`. New breaking versions get `/api/v2/...` with the old version kept alive through a deprecation window — simplest scheme for a client base that will soon include a mobile app that can't always force-update instantly |
| **Configuration** | 12-factor: `application.yml` per profile (`dev`, `staging`, `prod`), all secrets (DB creds, JWT signing key, Mapbox/FCM keys) injected via environment variables, never committed; production secrets sourced from the platform's secret manager |
| **Internal async/decoupling** | Spring `ApplicationEventPublisher` + `@TransactionalEventListener(phase = AFTER_COMMIT)` — e.g., `ReminderCreated` is published after the DB transaction commits, and the Notification module's listener reacts without the Reminder module knowing Notification exists. This in-process event bus is the seam that becomes a real message queue (Kafka/RabbitMQ) if/when a module is extracted (Section 19) |
| **Scheduled jobs** | Spring `@Scheduled` (or Quartz if job persistence/clustering is needed later): reconciliation sweep for missed geofence triggers, soft-delete purge, expired refresh-token cleanup |

### 5.3 Why Spring Boot over the alternative (NestJS)

| | Spring Boot 3 (Java) | NestJS (TypeScript) |
|---|---|---|
| Module boundary enforcement | Spring Modulith gives compile-time verification | Achievable via Nx/monorepo conventions, but not enforced by the framework itself |
| Geospatial support | Hibernate Spatial + PostGIS is first-class and mature | Works via TypeORM/Prisma + raw PostGIS queries, less native tooling |
| Team language unification with frontend | No (Java vs TypeScript) | Yes — one language across the stack, useful for a very small team |
| Enterprise auth/security | Spring Security is the industry reference implementation | `@nestjs/passport` is solid but less batteries-included |
| Learning curve for a small/student team | Steeper | Gentler if already comfortable with TS/Node |

**Recommendation: Spring Boot 3 + Spring Modulith.** The deciding factor is that the single most important non-functional requirement here — "modular monolith with boundaries that survive contact with a growing team and a future microservices split" — is a feature Spring Modulith provides mechanically, rather than a discipline the team has to maintain by hand. If the team is strongly TypeScript-first and the extra rigor is judged not worth the context-switch, NestJS with an Nx monorepo and strict module `index.ts` boundaries is a legitimate fallback — everything else in this document (DB schema, API design, auth flow, notification strategy) applies unchanged.

---

## 6. Database Schema

**Engine:** PostgreSQL 16 with the `postgis` extension enabled.

```mermaid
erDiagram
    USERS ||--o{ REMINDERS : owns
    USERS ||--o{ DEVICES : registers
    USERS ||--o{ REFRESH_TOKENS : holds
    REMINDERS ||--o{ REMINDER_ITEMS : contains
    REMINDERS ||--o{ REMINDER_TRIGGERS : fires
    DEVICES ||--o{ REFRESH_TOKENS : "issued on"
    REMINDER_TRIGGERS ||--o{ NOTIFICATION_DELIVERIES : results_in
    DEVICES ||--o{ NOTIFICATION_DELIVERIES : receives

    USERS {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        boolean is_email_verified
        boolean is_active
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at
    }
    REFRESH_TOKENS {
        uuid id PK
        uuid user_id FK
        uuid device_id FK
        varchar token_hash UK
        uuid replaced_by_id FK
        timestamptz issued_at
        timestamptz expires_at
        timestamptz revoked_at
    }
    DEVICES {
        uuid id PK
        uuid user_id FK
        varchar platform "web | android | ios"
        varchar push_token
        varchar push_provider "web_push | fcm"
        timestamptz last_seen_at
        boolean is_active
        timestamptz created_at
    }
    REMINDERS {
        uuid id PK
        uuid user_id FK
        varchar title
        text notes
        double latitude
        double longitude
        geography location "PostGIS Point,4326"
        int radius_meters
        boolean is_enabled
        varchar address_label
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at
    }
    REMINDER_ITEMS {
        uuid id PK
        uuid reminder_id FK
        varchar content
        boolean is_done
        int sort_order
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at
    }
    REMINDER_TRIGGERS {
        uuid id PK
        uuid reminder_id FK
        uuid user_id FK
        varchar dedup_key UK
        double distance_meters
        varchar status "pending|sent|failed|suppressed"
        timestamptz triggered_at
    }
    NOTIFICATION_DELIVERIES {
        uuid id PK
        uuid trigger_id FK
        uuid device_id FK
        varchar channel "web_push|fcm"
        varchar status
        timestamptz sent_at
        timestamptz delivered_at
        text error_message
    }
```

### Key DDL excerpts

```sql
CREATE EXTENSION IF NOT EXISTS postgis;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE users (
    id                 UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    email              VARCHAR(255) NOT NULL UNIQUE,
    password_hash      VARCHAR(255) NOT NULL,
    full_name          VARCHAR(255) NOT NULL,
    is_email_verified  BOOLEAN NOT NULL DEFAULT FALSE,
    is_active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at         TIMESTAMPTZ NULL
);

CREATE TABLE reminders (
    id             UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id        UUID NOT NULL REFERENCES users(id),
    title          VARCHAR(200) NOT NULL,
    notes          TEXT,
    latitude       DOUBLE PRECISION NOT NULL,
    longitude      DOUBLE PRECISION NOT NULL,
    location       GEOGRAPHY(Point, 4326) NOT NULL,
    radius_meters  INTEGER NOT NULL CHECK (radius_meters BETWEEN 50 AND 5000),
    is_enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    address_label  VARCHAR(500),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at     TIMESTAMPTZ NULL,
    created_by     UUID,
    updated_by     UUID
);

-- Spatial index: the single most important index in this schema.
CREATE INDEX idx_reminders_location ON reminders USING GIST (location);
CREATE INDEX idx_reminders_user_enabled ON reminders (user_id, is_enabled) WHERE deleted_at IS NULL;

CREATE TABLE reminder_triggers (
    id               UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    reminder_id      UUID NOT NULL REFERENCES reminders(id),
    user_id          UUID NOT NULL REFERENCES users(id),
    dedup_key        VARCHAR(150) NOT NULL UNIQUE,  -- e.g. reminder_id + entry-episode id
    distance_meters  DOUBLE PRECISION NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'pending',
    triggered_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

**Example proximity query** (server-side authoritative check, used by the fallback/reconciliation path described in Section 8):

```sql
SELECT id, title, radius_meters,
       ST_Distance(location, ST_MakePoint(:lng, :lat)::geography) AS distance_m
FROM reminders
WHERE user_id = :userId
  AND is_enabled = TRUE
  AND deleted_at IS NULL
  AND ST_DWithin(location, ST_MakePoint(:lng, :lat)::geography, radius_meters);
```

This is indexed (`idx_reminders_location`), correct on a spherical earth model, and avoids ever hand-writing haversine formulas in application code — a common source of subtle bugs in DIY geofencing implementations.

---

## 7. Authentication & Authorization Flow

**Approach:** stateless JWT access tokens + rotating refresh tokens. Chosen over pure server-side sessions specifically because the same mechanism must serve a browser today and a native Android client tomorrow — sessions require sticky routing or a shared session store and don't map cleanly onto how native mobile clients handle credentials; JWTs validate locally on any app instance with no shared state lookup required for the access token itself.

| Token | Lifetime | Storage (Web) | Storage (Future Android) |
|---|---|---|---|
| Access token (JWT, RS256) | 15 minutes | In-memory JS variable (never localStorage) | In-memory / secure app memory |
| Refresh token (opaque, random 256-bit) | 30 days, rotating | httpOnly, Secure, SameSite=Strict cookie | Android Keystore-backed encrypted storage |

**Rotation & reuse detection:** each refresh call issues a *new* refresh token and immediately revokes the old one (`revoked_at` set, `replaced_by_id` links to the new row). If a revoked refresh token is ever presented again, the entire token family (all descendants) is revoked and the user is forced to re-authenticate — this catches token theft (an attacker and the legitimate user both trying to use a stolen token) rather than silently allowing it.

- Passwords hashed with **Argon2id** (bcrypt as an acceptable fallback if the ops team prefers its maturity).
- Access tokens are validated per-request by Spring Security's OAuth2 Resource Server support (signature + expiry check, no DB hit) — this is what keeps the API layer stateless and horizontally scalable.
- Refresh tokens are stored **hashed** (SHA-256) in `refresh_tokens`, never in plaintext, so a DB leak doesn't expose usable tokens.
- Authorization for MVP is a single `USER` role; the `roles` claim in the JWT and a `ROLE_ADMIN` reservation exist from day one so an admin/support role can be added later without a token-format migration.

### Sequence Diagram — Login

```mermaid
sequenceDiagram
    actor U as User
    participant W as Web SPA
    participant API as API Layer (/api/v1/auth)
    participant IDN as Identity Module
    participant DB as PostgreSQL
    participant RD as Redis

    U->>W: Enter email + password
    W->>API: POST /api/v1/auth/login
    API->>IDN: LoginCommand
    IDN->>DB: SELECT user by email
    DB-->>IDN: user row (password_hash)
    IDN->>IDN: verify Argon2id hash
    alt invalid credentials
        IDN-->>API: AuthenticationFailedException
        API-->>W: 401 Unauthorized
    else valid credentials
        IDN->>IDN: generate JWT access token (15 min)
        IDN->>IDN: generate refresh token, hash it
        IDN->>DB: INSERT refresh_tokens
        IDN->>RD: rate-limit counter reset (login success)
        IDN-->>API: {accessToken, refreshToken}
        API-->>W: 200 OK, Set-Cookie: refreshToken (httpOnly)<br/>body: {accessToken, user}
        W->>W: store accessToken in memory
    end
```

---

## 8. Location & Proximity Detection Strategy

This is the crux of the whole system, and it must be described honestly rather than optimistically: **a browser tab cannot reliably watch GPS and fire alarms while it is closed.** Any credible architecture has to be explicit about that limitation and design around it, rather than pretend web geofencing behaves like native geofencing.

### Dual strategy

| | Web (today) | Android (future) |
|---|---|---|
| **Primary mechanism** | Foreground polling via the browser `Geolocation.watchPosition()` API while the PWA is open; client compares current position against the locally cached reminder list (Haversine, cheap) for instant feedback | **OS-level Geofencing API** (Google Play Services `GeofencingClient`) — the OS itself monitors up to 100 geofences per app, efficiently, in the background, using low-power location hardware, and wakes the app via a `PendingIntent` on enter/exit. This is dramatically more battery-efficient and reliable than app-level polling |
| **Background support** | Best-effort only: if installed as a PWA and the browser supports the Periodic Background Sync API (Chrome/Android), a periodic sync can ping the server with last-known location; this is *not* guaranteed and should be presented to users as "keep the app open for reliable alerts" | Full background support via `WorkManager` + the Geofencing API, independent of whether the app is foregrounded, backgrounded, or the device rebooted (geofences are re-registered on `BOOT_COMPLETED`) |
| **Authoritative fallback / reconciliation** | Server-side: if the client opts in to sending periodic coarse location pings (e.g., every 2–5 minutes while app is open, or on each Background Sync event), the backend runs the `ST_DWithin` query from Section 6 and can trigger a Web Push notification even if the client-side JS check was missed | Same server-side reconciliation exists for cross-device consistency (e.g., a reminder edited on web should still work correctly if the Android geofence hasn't re-synced yet) but is a safety net, not the primary trigger path |
| **Accuracy floor** | Consumer GPS in dense urban areas commonly drifts 20–50m; the UI enforces a **minimum radius of 100m** (configurable down to 50m with a warning) to avoid false triggers | Same floor; Android's Geofencing API additionally exposes `setNotificationResponsiveness()` to trade battery for latency |

**Why this design, not something simpler:** a naive design would just poll the server with GPS coordinates every N seconds from the browser, forever. That drains battery, breaks the instant the tab is closed, and doesn't lay any groundwork for Android. The design above instead treats **on-device geofence evaluation as the long-term source of truth** (which is exactly how Android will work), with the web client's foreground polling as a stopgap and the server-side `ST_DWithin` check as a cross-cutting reconciliation/audit mechanism that both platforms share. That shared reconciliation path is also what makes the notification pipeline (Section 9) work identically regardless of which side detected the entry.

---

## 9. Notification / Alarm Strategy

**Design principle:** the Notification module doesn't know or care *how* a geofence entry was detected (client-side JS, native Android Geofencing API, or server-side reconciliation) — it only consumes a `GeofenceEntered` domain event and a target `Device`. This is what lets Web Push and FCM sit behind one interface.

```mermaid
sequenceDiagram
    participant GEO as Geofence Engine
    participant RD as Redis (dedup lock)
    participant DB as PostgreSQL
    participant NOT as Notification Module
    participant WP as Web Push Service
    participant SW as Browser Service Worker

    GEO->>RD: SETNX dedup:{reminder_id}:{episode} (TTL = cooldown)
    alt lock already held (duplicate within cooldown)
        RD-->>GEO: lock not acquired
        GEO->>GEO: suppress — no notification sent
    else lock acquired
        RD-->>GEO: lock acquired
        GEO->>DB: INSERT reminder_triggers (status=pending)
        GEO->>NOT: publish GeofenceEntered(reminderId, userId)
        NOT->>DB: load reminder items + active devices for user
        NOT->>WP: POST push message (VAPID-signed)
        WP-->>SW: push event delivered
        SW->>SW: showNotification(title, itemList)
        NOT->>DB: UPDATE reminder_triggers status=sent<br/>INSERT notification_deliveries
    end
```

### Duplicate-alert prevention (the "avoid duplicate alerts" requirement, explicitly)

Three layers, deliberately redundant:

1. **Enter/exit state machine per reminder-device pair.** A trigger only fires on a true *transition* from outside → inside, tracked via a `currently_inside` flag, not on every position update while already inside. This eliminates the obvious case of "still standing at the location, why does it keep alerting me."
2. **Redis distributed lock with cooldown TTL** (`SETNX dedup:{reminderId}:{episode}` with a TTL, e.g., 30 minutes). This handles GPS jitter causing rapid enter/exit/enter oscillation at a geofence boundary, and also handles the case of *multiple devices* (web + future Android) independently detecting the same entry — only the first one to acquire the lock triggers a send.
3. **Unique DB constraint on `reminder_triggers.dedup_key`** as a last-resort safety net in case the Redis lock is ever bypassed (e.g., Redis briefly unavailable) — a duplicate insert fails at the database level rather than silently double-sending.

### Channel abstraction

```
NotificationPort (interface)
 ├── WebPushAdapter    — today, VAPID keys, Notification API payload {title, body, icon, data:{reminderId}}
 └── FcmAdapter         — future, high-priority FCM data message so the OS can wake the app
                           reliably even in Doze mode
```

Both adapters write to the same `notification_deliveries` table with a `channel` discriminator, so delivery success/failure reporting, retry logic, and analytics are channel-agnostic from day one.

---

## 10. API Design

All endpoints are versioned under `/api/v1`. Every authenticated endpoint requires `Authorization: Bearer <accessToken>`.

| Method | Endpoint | Description | Auth |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Create account | No |
| POST | `/api/v1/auth/login` | Authenticate, issue tokens | No |
| POST | `/api/v1/auth/refresh` | Rotate refresh token, issue new access token | Refresh cookie |
| POST | `/api/v1/auth/logout` | Revoke current refresh token | Yes |
| GET | `/api/v1/users/me` | Current user profile | Yes |
| GET | `/api/v1/reminders` | List user's reminders (paginated, filterable by enabled state) | Yes |
| POST | `/api/v1/reminders` | Create a reminder (title, lat/lng, radius, items[]) | Yes |
| GET | `/api/v1/reminders/{id}` | Get one reminder with items | Yes |
| PUT | `/api/v1/reminders/{id}` | Full update | Yes |
| PATCH | `/api/v1/reminders/{id}/toggle` | Enable/disable | Yes |
| DELETE | `/api/v1/reminders/{id}` | Soft delete | Yes |
| POST | `/api/v1/reminders/{id}/items` | Add item to checklist | Yes |
| PUT | `/api/v1/reminders/{id}/items/{itemId}` | Edit item | Yes |
| DELETE | `/api/v1/reminders/{id}/items/{itemId}` | Remove item | Yes |
| GET | `/api/v1/locations/search?q=` | Proxy/geocode search (server-side, so the API key never ships to the client for this call) | Yes |
| POST | `/api/v1/geofence/check` | Client sends current lat/lng; server runs `ST_DWithin` and returns any newly-triggered reminders (web fallback / reconciliation path) | Yes |
| POST | `/api/v1/devices` | Register a device + push token (web or future Android) | Yes |
| DELETE | `/api/v1/devices/{id}` | Unregister a device | Yes |
| GET | `/api/v1/notifications` | Notification/trigger history | Yes |

**Standard response envelope (errors):**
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

### Sequence Diagram — Create Reminder

```mermaid
sequenceDiagram
    actor U as User
    participant W as Web SPA
    participant API as API Layer
    participant REM as Reminder Module
    participant DB as PostgreSQL
    participant RD as Redis
    participant EVT as Event Bus

    U->>W: Places pin, sets title/items/radius, saves
    W->>W: Zod client-side validation
    W->>API: POST /api/v1/reminders
    API->>API: Bean Validation on DTO
    API->>REM: CreateReminderCommand
    REM->>REM: build Reminder aggregate (domain rules: radius bounds, item limits)
    REM->>DB: INSERT reminders, reminder_items (single transaction)
    DB-->>REM: committed
    REM->>RD: evict cached reminder list for user
    REM->>EVT: publish ReminderCreated (after commit)
    REM-->>API: ReminderDTO
    API-->>W: 201 Created, body: ReminderDTO
    W->>W: optimistic cache update (TanStack Query)
```

---

## 11. Data Flow — Geofence Entry (End-to-End)

```mermaid
sequenceDiagram
    participant Dev as Device (Web foreground JS OR future Android GeofencingClient)
    participant API as API Layer
    participant GEO as Geofence Engine
    participant DB as PostgreSQL (PostGIS)
    participant RD as Redis
    participant NOT as Notification Module
    participant Push as Web Push / FCM
    participant U as User

    Dev->>Dev: Detects position within radius of a saved reminder
    alt Web (foreground)
        Dev->>API: POST /api/v1/geofence/check {lat, lng}
        API->>DB: ST_DWithin query against user's enabled reminders
        DB-->>API: matching reminders + distance
    else Future Android (native geofence fires)
        Dev->>API: POST /api/v1/geofence/check {reminderId, lat, lng} (background call via WorkManager)
    end
    API->>GEO: evaluate transition (was outside, now inside?)
    GEO->>RD: SETNX dedup:{reminderId}:{episode}
    alt duplicate / still inside cooldown
        GEO-->>API: no-op
    else genuine new entry
        GEO->>DB: INSERT reminder_triggers
        GEO->>NOT: publish GeofenceEntered
        NOT->>DB: fetch reminder items + active devices
        NOT->>Push: send notification payload {title, items[]}
        Push-->>Dev: OS displays notification
        Dev-->>U: Alarm/notification shown with item list
    end
```

**Key point for the mobile future:** the `/api/v1/geofence/check` contract is identical whether the caller is the web foreground poller or a future Android background worker reacting to a native geofence transition. This is precisely why the backend needs no redesign to onboard Android — Section 18 expands on this.

---

## 12. Security Considerations

- **Transport:** TLS everywhere (HSTS enabled); no plaintext HTTP in any environment.
- **Password storage:** Argon2id with per-user salt; no reversible encryption of credentials.
- **Token handling:** access token never persisted to `localStorage`/`sessionStorage` (mitigates XSS token theft); refresh token in httpOnly cookie (mitigates JS-based theft) with CSRF protection (SameSite=Strict + a double-submit CSRF token on state-changing requests, since the refresh flow relies on a cookie).
- **Input validation:** every DTO validated at the boundary (Bean Validation) before touching domain logic; PostGIS/JPA parameterized queries eliminate SQL injection risk (no string-concatenated SQL anywhere).
- **Rate limiting:** aggressive limits on `/auth/login` and `/auth/register` (defends against credential stuffing and account enumeration); general API limits protect against runaway clients or abuse.
- **CORS:** locked to the known SPA origin(s) only; no wildcard origins in production.
- **Secrets management:** DB credentials, JWT signing keys, Mapbox/FCM keys pulled from the platform secret manager at runtime, never committed to source control, rotated periodically.
- **Least privilege:** the application's DB user has only the privileges it needs (no superuser); migrations run under a separate, more-privileged role during deploy only.
- **Dependency hygiene:** automated dependency vulnerability scanning (e.g., GitHub Dependabot / Snyk) in CI.
- **Audit logging:** authentication events, reminder deletions, and refresh-token reuse detections are logged with user ID + trace ID for forensic review, with no sensitive payload data included.
- **Push token handling:** device push tokens treated as sensitive — never logged, deleted immediately on device unregister or account deletion.
- **Data minimization:** raw GPS coordinates sent for reconciliation checks are not retained beyond what's needed to compute the trigger — only the resulting trigger event is persisted, not a location history log (also relevant if the product later needs to make privacy claims to users about location tracking).

---

## 13. Scalability Considerations (While Staying a Monolith)

A monolith does **not** mean "can't scale" — it means "scales as one unit, replicated." That's sufficient well past the scale this product needs for the foreseeable future.

| Technique | How it applies here |
|---|---|
| **Stateless app tier** | Because auth is JWT-based (Section 7), any of N running instances of the monolith can serve any request — no session affinity required. This lets the load balancer round-robin freely. |
| **Horizontal scaling** | Run 2+ container instances behind the load balancer; scale out during traffic spikes, scale back down off-peak. |
| **Database read scaling** | Add a Postgres read replica if reminder-list reads start to dominate; route read-heavy queries (e.g., `GET /reminders`) to the replica while writes go to the primary. |
| **Connection pooling** | HikariCP tuned per instance to avoid exhausting Postgres connections as instance count grows. |
| **Caching hot paths** | Redis-cached per-user reminder lists avoid a DB round-trip on every map load. |
| **Async work off the request thread** | Notification dispatch happens via the internal event bus *after* the HTTP response for reminder creation/geofence check has already returned — the user isn't waiting on push-delivery latency. |
| **Spatial index** | The GiST index on `reminders.location` keeps `ST_DWithin` queries fast even with millions of reminder rows. |
| **CDN for static assets** | The React SPA build is served from a CDN, not the app servers, so static asset traffic never competes with API capacity. |
| **Background jobs isolated from request path** | Scheduled reconciliation/cleanup jobs run on a schedule, not inline with user requests, and can be moved to a dedicated worker instance later if their load becomes non-trivial — which is a one-line deployment config change, not a redesign, because they're already decoupled via the event bus. |

This gets a modular monolith comfortably to the "thousands to low hundreds-of-thousands of users" range described in the requirements without touching the architecture — only the deployment topology (instance count, replica count) needs to change.

---

## 14. Offline / Mobile-Readiness

Even before an Android app exists, the web app is built so that "mobile-readiness" isn't an afterthought:

- **Idempotent APIs:** `POST /reminders` and similar mutating calls accept an optional client-generated idempotency key, so a flaky mobile network retry doesn't create duplicate reminders.
- **ETags / conditional GET:** `GET /reminders` supports `If-None-Match`, letting a client (especially a bandwidth-conscious mobile client) skip re-downloading unchanged data.
- **Local caching:** the PWA caches the last-known reminder list in IndexedDB via TanStack Query's persistence layer, so the map/list view still renders (read-only) with no network — the same "cache-then-sync" shape an Android app would use with a local Room database.
- **API versioning already in place** (Section 5.2) means the mobile app can lag a version behind the web app without breaking, which matters because app-store releases can't be pushed instantly the way a web deploy can.
- **Unified `Device` concept** (Section 6) means push-token registration, multi-device notification fan-out, and "this reminder synced across your devices" are already modeled, not bolted on later.
- **Server-authoritative geofence reconciliation** (Section 8) means the mobile app's local geofence state and the server's understanding of "did this fire" are never allowed to drift silently — both platforms report through the same `/geofence/check` contract.

---

## 15. Deployment Architecture

```mermaid
graph TB
    subgraph Internet
        USR["Users (Browser)"]
    end

    subgraph CDNLayer["CDN"]
        CDN["Static SPA build<br/>(CloudFront / Cloudflare)"]
    end

    subgraph Cloud["Cloud Environment (e.g., AWS / GCP / Railway)"]
        subgraph EdgeL["Edge"]
            ALB["Load Balancer<br/>TLS termination"]
        end
        subgraph Compute["Compute — Auto-scaling group"]
            A1["Monolith Container #1"]
            A2["Monolith Container #2"]
        end
        subgraph Managed["Managed Data Services"]
            PGP[("Managed PostgreSQL<br/>+ PostGIS<br/>(automated backups)")]
            RDM[("Managed Redis")]
        end
        SEC["Secrets Manager"]
    end

    subgraph CI["CI/CD"]
        GH["GitHub Actions:<br/>test → build image → push registry → deploy"]
        REG["Container Registry"]
    end

    USR -->|static assets| CDN
    USR -->|API calls, TLS| ALB
    ALB --> A1 & A2
    A1 & A2 --> PGP
    A1 & A2 --> RDM
    A1 & A2 -.->|read secrets at boot| SEC
    GH --> REG
    REG --> A1 & A2
```

- **Single artifact:** the monolith builds to one Docker image; CI runs the test suite, builds the image, pushes to a registry, and deploys — one pipeline, one rollback target.
- **Environments:** `dev` → `staging` → `prod`, each with its own database and config, promoted via the same image (never rebuilt per-environment) to guarantee what was tested is what ships.
- **Managed data services:** Postgres and Redis are managed offerings (RDS/Cloud SQL/Railway Postgres, ElastiCache/Upstash), not self-hosted — for a small team, database operations (backups, patching, failover) are exactly the kind of undifferentiated work worth paying to outsource.
- **Budget-appropriate options:** for a student/early-startup budget, Railway, Render, or Fly.io host the container + managed Postgres/Redis add-ons cheaply with minimal ops overhead; the same Docker image moves to AWS ECS Fargate / GCP Cloud Run without modification if/when enterprise-grade infra (VPC isolation, WAF, multi-AZ) is needed.
- **Zero-downtime deploys:** rolling deployment (new instance passes health check before old instance is drained) — straightforward with 2 instances behind a load balancer.

---

## 16. Monitoring & Observability

| Concern | Tool | Notes |
|---|---|---|
| Health checks | Spring Boot Actuator (`/actuator/health`, `/actuator/info`) | Load balancer uses this for instance health |
| Metrics | Micrometer → Prometheus → Grafana dashboards | Request latency/throughput per endpoint, JVM metrics, DB pool utilization, notification delivery success rate |
| Structured logs | Logback (JSON) → shipped to a log aggregator (Grafana Loki, or ELK if already in the team's toolkit) | Correlation ID on every log line ties a request across all modules touched |
| Distributed-tracing readiness | OpenTelemetry instrumentation from day one, even though there's only one service today | Traces already exist per-module internally; this is *specifically* what makes the eventual microservices split (Section 19) observable on day one rather than requiring a tracing retrofit |
| Error tracking | Sentry (or similar) | Captures unhandled exceptions with stack trace + request context, deduplicated and alertable |
| Uptime monitoring | UptimeRobot / Better Uptime (cheap) or a cloud-native equivalent | External synthetic check hitting `/actuator/health` and a critical user-facing endpoint |
| Alerting | Grafana Alerting or PagerDuty, thresholds on error rate, latency P95, and notification-delivery failure rate | Notification delivery failure is treated as a first-class alertable metric — it's the core value proposition of the product |
| Business metrics dashboard | Simple Grafana panel over Postgres/metrics: reminders created per day, trigger-to-notification latency, active devices | Cheap to build, high signal for product health |

---

## 17. Recommended Folder Structure

### Backend (Spring Boot, package-by-module)

```
pingo-backend/
├── src/main/java/com/pingo/
│   ├── identity/
│   │   ├── interfaces/        # AuthController, UserController, DTOs
│   │   ├── application/       # LoginUseCase, RegisterUseCase, TokenRefreshUseCase
│   │   ├── domain/             # User, RefreshToken entities, domain rules
│   │   └── infrastructure/    # JpaUserRepository, PasswordEncoderAdapter
│   ├── reminder/
│   │   ├── interfaces/
│   │   ├── application/
│   │   ├── domain/             # Reminder aggregate, ReminderItem, radius rules
│   │   └── infrastructure/    # JpaReminderRepository, MapboxGeocodeAdapter
│   ├── geofence/
│   │   ├── interfaces/
│   │   ├── application/       # GeofenceCheckUseCase
│   │   ├── domain/             # Enter/exit state machine, dedup rules
│   │   └── infrastructure/    # RedisDedupLockAdapter
│   ├── notification/
│   │   ├── interfaces/
│   │   ├── application/
│   │   ├── domain/             # NotificationPort interface
│   │   └── infrastructure/    # WebPushAdapter, FcmAdapter (future)
│   ├── device/
│   │   ├── interfaces/ application/ domain/ infrastructure/
│   ├── shared/
│   │   ├── audit/              # Auditable base entity, AuditorAware
│   │   ├── exception/          # GlobalExceptionHandler, domain exception base
│   │   ├── security/           # JWT filter, SecurityConfig
│   │   └── validation/         # Custom validators (@ValidRadius)
│   └── PingoApplication.java
├── src/main/resources/
│   ├── application.yml
│   ├── application-dev.yml / -staging.yml / -prod.yml
│   └── db/migration/          # Flyway SQL migrations, versioned
└── src/test/java/com/pingo/... # mirrors main, + ModulithTest for boundary verification
```

### Frontend (React, feature-sliced)

```
pingo-web/
├── src/
│   ├── features/
│   │   ├── auth/               # LoginForm, RegisterForm, useAuth store
│   │   ├── reminders/          # ReminderList, ReminderForm, useReminders (TanStack Query)
│   │   ├── map/                # MapView, MarkerLayer, RadiusCircle, LocationSearch
│   │   └── notifications/      # push subscription setup, notification history view
│   ├── shared/
│   │   ├── api/                 # generated OpenAPI client, axios/fetch wrapper, auth interceptor
│   │   ├── components/          # shadcn/ui-based shared components
│   │   └── lib/                  # zod schemas mirrored from backend DTOs
│   ├── app/
│   │   ├── routes.tsx
│   │   └── providers.tsx        # QueryClientProvider, ThemeProvider
│   └── main.tsx
├── public/
│   ├── manifest.json
│   └── service-worker.ts        # Workbox config, push event handler
└── vite.config.ts
```

---

## 18. Future Migration Path to Android

Because the backend already exposes a versioned, stateless, JSON REST API with a `Device` abstraction and a channel-agnostic notification pipeline, adding Android is additive, not a redesign:

1. **API consumption:** the Android app is a Retrofit (or Ktor) client against the exact same `/api/v1` endpoints. Ideally the Kotlin data classes are generated from the same OpenAPI spec that generates the TypeScript client, keeping both platforms contractually in sync with zero duplicated effort.
2. **Auth:** identical JWT + refresh flow; the refresh token is stored in Android Keystore-backed `EncryptedSharedPreferences` instead of an httpOnly cookie, but the server-side logic (Section 7) doesn't change — it's just a different, equally secure, storage mechanism on the client.
3. **Background location — this is the headline capability the web app can't fully deliver:**
   - Register geofences with Google Play Services' `GeofencingClient` (up to 100 per app) whenever the local reminder cache changes.
   - Handle transitions via a `BroadcastReceiver` → `GeofenceBroadcastReceiver`, which enqueues a `WorkManager` job (survives process death, retries with backoff) that calls `POST /api/v1/geofence/check` — the *same endpoint* the web fallback already uses.
   - Re-register all active geofences on `BOOT_COMPLETED` (geofences don't survive a device reboot otherwise).
   - Request Android 10+ "Allow all the time" background location permission with a clear in-app rationale screen *before* the system prompt (required for approval on Play Store review and for a good user experience) — and gracefully degrade to foreground-only geofencing if the user declines.
   - Guide users to exempt the app from aggressive battery optimization (OEM-specific, e.g., Xiaomi/Samsung) if notifications are found to be unreliable — a known real-world Android geofencing pitfall worth documenting in-app.
4. **Offline-first local store:** a Room database mirrors the reminder list (same shape as the IndexedDB cache on web), with a sync worker reconciling against the server on connectivity change — the "cache-then-sync" pattern already established by the PWA (Section 14) is simply re-implemented natively.
5. **Push:** register the FCM token via `POST /api/v1/devices` (already modeled generically), and the existing `NotificationPort`/`FcmAdapter` seam in the backend (Section 9) starts handling deliveries — no backend redesign, just implementing the already-defined adapter.
6. **No backend schema change required:** `devices.platform = 'android'`, `devices.push_provider = 'fcm'` are already valid enum values in the Section 6 schema.

---

## 19. Future Migration Path to Microservices (If the Product Grows Significantly)

This is presented as an *option to keep open*, not a plan to execute soon — for the scale described in the requirements, staying a monolith is the correct choice for years, not months (see Section 20). If the product eventually reaches a scale or team size where it becomes worthwhile:

**Recommended extraction order, using the Strangler Fig pattern (extract one module at a time, keep the monolith serving everything else):**

1. **Notification module first.** It's already the most decoupled (event-driven, no other module depends on it synchronously), has a clear scaling driver (push volume spikes independent of API traffic), and extracting it forces the introduction of a real message broker (RabbitMQ/Kafka) in place of the in-process Spring event bus — a natural, low-risk first step since the domain event contract (`GeofenceEntered`) is already explicit.
2. **Geofence Engine second**, if proximity-check volume (from many concurrent mobile clients pinging in) becomes a hot spot independent of general API load — it can be scaled and deployed independently, potentially even moved closer to a specialized geospatial datastore.
3. **Identity/Auth**, if there's a reason to centralize authentication across multiple products (not just Pingo) — often replaced by an external IdP (Auth0, Keycloak) rather than a hand-rolled microservice at that point.
4. **Reminder & Location and Device & Sync typically stay together longest** — they're the core domain, tightly related, and splitting them rarely pays for itself.

**What has to be added at that point, deliberately not built prematurely today:**
- An API gateway (currently the monolith's own controller layer serves this role).
- A message broker replacing the in-process event bus.
- Per-service databases (or at minimum schema ownership boundaries) replacing shared-table access — the module-owns-its-tables discipline from Section 3 is what makes this tractable instead of a multi-month untangling project.
- Distributed tracing correlation across service boundaries (already instrumented per Section 16, so this is a continuation, not a new effort).

---

## 20. Tradeoffs and Final Recommendation

| Decision | Alternative considered | Why rejected (for now) |
|---|---|---|
| Modular monolith | Microservices from day one | Massive operational overhead (N deployments, service discovery, distributed transactions for what is fundamentally a small, cohesive domain) with no benefit at this user scale |
| Spring Boot + Spring Modulith | NestJS (single-language stack) | Spring Modulith's compile-time module boundary enforcement is a better fit for the stated requirement of "clean boundaries for future extraction"; NestJS remains a legitimate choice if team composition favors it |
| JWT + rotating refresh token | Pure server-side sessions | Sessions require shared/sticky state across instances and don't map cleanly onto a future native mobile client; JWT keeps the API tier stateless and scales the same way for web and Android |
| PostgreSQL + PostGIS | MongoDB with geo-indexes | The domain (users, reminders, items, devices) is inherently relational with real foreign-key integrity needs; PostGIS gives correct, indexed radius queries that would otherwise be reimplemented by hand |
| On-device geofencing as long-term source of truth, server as reconciliation | Server-only polling-based geofencing | Server-only polling doesn't survive a closed browser tab or backgrounded phone reliably, and burns battery; on-device (native Android Geofencing API, browser watchPosition as a stopgap) is the only approach that's actually reliable, with the server providing dedup/audit/cross-device consistency |
| Mapbox GL JS | Google Maps / OpenStreetMap+Leaflet | Best balance of cost, UX polish, and — decisively — a matching native Android SDK that carries the map integration pattern forward with minimal relearning |

### Final Recommendation

Build Pingo as a **single Spring Boot 3 modular monolith** (Java 21, Spring Modulith, PostgreSQL+PostGIS, Redis), with a **React + TypeScript PWA frontend** using Mapbox GL JS, JWT-based stateless auth with rotating refresh tokens, and a channel-agnostic notification pipeline (Web Push today, FCM-ready for Android). This combination delivers every enterprise pattern the requirements call for (clean/hexagonal layering, DDD-inspired modules, repository pattern, DTOs, validation, audit fields, soft delete, API versioning, caching, rate limiting) inside **one deployable artifact**, which is what keeps this realistic for a small team to actually build and operate — while ensuring that both the Android app and, if the product eventually earns it, a microservices split are additive changes rather than rewrites.
