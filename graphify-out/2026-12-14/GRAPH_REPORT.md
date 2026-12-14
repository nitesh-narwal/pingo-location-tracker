# Graph Report - location-tracker  (2026-12-11)

## Corpus Check
- 209 files · ~145,650 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 1782 nodes · 3940 edges · 116 communities (105 shown, 11 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 231 edges (avg confidence: 0.77)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- mvnw
- org.junit.jupiter.api.Test
- LocationTrackerApplication
- me.niteshh:location-tracker
- JwtService
- TriggerStatus
- PingoProperties
- org.springframework.http.HttpStatus
- NotificationDispatchService.java
- Reminder
- org.springframework.context.annotation.Configuration
- Pingo — Location-Based Shopping & Task Reminder Platform
- DeviceController.java
- org.springframework.data.domain.Pageable
- GeofenceCheckUseCase
- leaflet.js
- org.springframework.transaction.annotation.Transactional
- ValidRadius
- Converting Pingo to an Android App — Step-by-Step
- ReminderRepository
- Reminder
- jakarta.servlet.http.HttpServletRequest
- JsonAuthEntryPoints.java
- DeleteReminderUseCase.java
- CLAUDE.md
- UpdateReminderUseCase
- NotificationController.java
- CurrentUser.java
- DeviceLookupPort
- NotificationDelivery
- WebPushAdapter
- manifest.json
- smoke_test.py
- FcmAdapter.java
- CreateReminderUseCase
- Jt
- m
- e
- k
- RedisCacheConfig.java
- DeviceNotFoundException
- InvalidTimeWindowException
- RefreshTokenReuseDetectedException
- UserNotFoundException
- GeoUtil.java
- OpenApiConfig.java
- F
- LocationTrackerApplicationTests.java
- AsyncConfig.java
- SchedulingConfig.java
- DeliveryStatus
- Je
- make_env.sh
- sw.js
- JwtService
- User
- RefreshTokenRepository
- LoginUseCase
- .register
- DuplicateEmailException
- Store
- PingoBridge
- .show
- OsmGeocodeAdapter
- OneFix
- .onReceive
- ShellBridge
- Override
- .normalize
- ToggleReminderUseCase
- Compass
- RefreshCookieUtil
- .words
- .granted
- Converting Pingo to an Android App — Step-by-Step
- SoftDeletable
- ReminderGeoQueryService.java
- .onClick
- Pingo Backend
- PublicConfigController
- Fix
- DeviceLookupPort
- GeocodeRouter
- Voice
- MapboxGeocodeAdapter
- RsaKeyConfig.java
- .get
- UserPurgeJob.java
- PingoPropertiesTest
- AuthenticationFailedException
- InvalidRadiusException
- InvalidRefreshTokenException
- RefreshTokenReuseDetectedException
- RegistrationClosedException
- ReminderItemNotFoundException
- TooManyItemsException
- UserNotFoundException.java
- WrongPasswordException
- DomainException
- .nearest
- gradlew
- pingo-web/README.md
- 5. Backend Architecture
- build-apk.sh
- 17. Recommended Folder Structure
- Fix
- PushMessage
- ToggleReminderUseCase
- Device
- .nearest

## God Nodes (most connected - your core abstractions)
1. `MainActivity` - 68 edges
2. `PingoProperties` - 63 edges
3. `Reminder` - 43 edges
4. `WatchService` - 33 edges
5. `ReminderRepository` - 32 edges
6. `Store` - 31 edges
7. `EngineTest` - 31 edges
8. `Place` - 30 edges
9. `UserRepository` - 28 edges
10. `PingoBridge` - 26 edges

## Surprising Connections (you probably didn't know these)
- `locate()` --indirect_call--> `p()`  [INFERRED]
  src/main/resources/static/app.js → src/main/resources/static/vendor/leaflet/leaflet.js
- `render()` --indirect_call--> `a()`  [INFERRED]
  src/main/resources/static/app.js → src/main/resources/static/vendor/leaflet/leaflet.js
- `alertItems()` --indirect_call--> `i()`  [INFERRED]
  src/main/resources/static/app.js → src/main/resources/static/vendor/leaflet/leaflet.js
- `MainActivity` --implements--> `Page`  [EXTRACTED]
  android/app/src/main/java/me/niteshh/pingo/MainActivity.java → android/app/src/main/java/me/niteshh/pingo/Bus.java
- `MainActivity` --references--> `Compass`  [EXTRACTED]
  android/app/src/main/java/me/niteshh/pingo/MainActivity.java → android/app/src/main/java/me/niteshh/pingo/Compass.java

## Import Cycles
- None detected.

## Communities (116 total, 11 thin omitted)

### Community 0 - "mvnw"
Cohesion: 0.33
Nodes (6): mvnw script, clean(), die(), exec_maven(), set_java_home(), verbose()

### Community 1 - "org.junit.jupiter.api.Test"
Cohesion: 0.53
Nodes (3): ApplicationModules, Test, ModularityTests

### Community 4 - "JwtService"
Cohesion: 0.18
Nodes (12): AuthResult, AuthController, HttpServletRequest, PostMapping, RequestMapping, ResponseEntity, RestController, AuthResponse (+4 more)

### Community 5 - "TriggerStatus"
Cohesion: 0.05
Nodes (108): adopt(), adoptSpot(), alertItems(), announce(), api(), ApiError, applyConfig(), arrowAngle() (+100 more)

### Community 6 - "PingoProperties"
Cohesion: 0.17
Nodes (7): Transactional, Entity, Getter, NoArgsConstructor, Setter, Table, RefreshToken

### Community 7 - "org.springframework.http.HttpStatus"
Cohesion: 0.30
Nodes (11): ExceptionHandler, MethodArgumentNotValidException, RestControllerAdvice, ErrorResponse, GlobalExceptionHandler, AccessDeniedException, AuthenticationException, HttpServletRequest (+3 more)

### Community 8 - "NotificationDispatchService.java"
Cohesion: 0.26
Nodes (7): DeviceView, ApplicationEventPublisher, Component, Logger, NotificationDispatchService, NotificationDeliveryRepository, NotificationFailed

### Community 9 - "Reminder"
Cohesion: 0.11
Nodes (21): Component, Logger, Scheduled, Transactional, ReminderPurgeJob, Service, Transactional, RemoveItemUseCase (+13 more)

### Community 10 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.05
Nodes (46): AccessDeniedHandler, AuthenticationEntryPoint, Claims, CorsConfigurationSource, EnableWebSecurity, FilterRegistrationBean, HttpSecurity, OncePerRequestFilter (+38 more)

### Community 11 - "Pingo — Location-Based Shopping & Task Reminder Platform"
Cohesion: 0.05
Nodes (37): 10. API Design, 11. Data Flow — Geofence Entry (End-to-End), 12. Security Considerations, 13. Scalability Considerations (While Staying a Monolith), 14. Offline / Mobile-Readiness, 15. Deployment Architecture, 16. Monitoring & Observability, 17. Recommended Folder Structure (+29 more)

### Community 12 - "DeviceController.java"
Cohesion: 0.19
Nodes (7): DeviceLookupService, Override, Service, Service, Transactional, UnregisterDeviceUseCase, DeviceRepository

### Community 13 - "org.springframework.data.domain.Pageable"
Cohesion: 0.15
Nodes (10): LocationSearchPort, LocationSearchResult, Service, SearchLocationUseCase, Cached, LocationSearchResponse, GetMapping, RequestMapping (+2 more)

### Community 14 - "GeofenceCheckUseCase"
Cohesion: 0.06
Nodes (31): JpaRepository, GeofenceCheckUseCase, ApplicationEventPublisher, Service, Transactional, GeofenceTriggerResult, Entity, Getter (+23 more)

### Community 15 - "leaflet.js"
Cohesion: 0.07
Nodes (7): a(), Ci(), ei(), ii(), l(), ri(), x()

### Community 16 - "org.springframework.transaction.annotation.Transactional"
Cohesion: 0.12
Nodes (17): PatchMapping, CreateReminderRequest, ReminderItemRequest, ReminderItemResponse, ReminderItemUpdateRequest, ReminderResponse, UpdateReminderRequest, DeleteMapping (+9 more)

### Community 17 - "ValidRadius"
Cohesion: 0.26
Nodes (9): Constraint, ConstraintValidator, ConstraintValidatorContext, Documented, Retention, Override, RadiusValidator, ValidRadius (+1 more)

### Community 18 - "Converting Pingo to an Android App — Step-by-Step"
Cohesion: 0.29
Nodes (7): Auth, Devices (Web Push subscription), Full endpoint contract, Geofence check (the web-side reconciliation call), Location search (server-side Mapbox proxy), Notification history, Reminders

### Community 19 - "ReminderRepository"
Cohesion: 0.11
Nodes (13): Override, Service, Transactional, ReminderGeoQueryService, Pageable, Service, Transactional, ReminderQueryService (+5 more)

### Community 20 - "Reminder"
Cohesion: 0.12
Nodes (11): GeometryFactory, Entity, Getter, NoArgsConstructor, Point, Setter, SQLRestriction, Table (+3 more)

### Community 21 - "jakarta.servlet.http.HttpServletRequest"
Cohesion: 0.16
Nodes (8): CreateReminderCommand, UpdateReminderCommand, AlertRule, TriggerOn, ARRIVE, LEAVE, Test, ReminderAlertTest

### Community 22 - "JsonAuthEntryPoints.java"
Cohesion: 0.08
Nodes (9): Core, Context, JSONArray, Engine, Item, JSONObject, Place, EngineTest (+1 more)

### Community 23 - "DeleteReminderUseCase.java"
Cohesion: 0.36
Nodes (5): DeleteReminderUseCase, ApplicationEventPublisher, Service, Transactional, ReminderDeleted

### Community 28 - "UpdateReminderUseCase"
Cohesion: 0.31
Nodes (5): ApplicationEventPublisher, Service, Transactional, UpdateReminderUseCase, ReminderUpdated

### Community 29 - "NotificationController.java"
Cohesion: 0.27
Nodes (6): NotificationDeliveryResponse, GetMapping, Pageable, RequestMapping, RestController, NotificationController

### Community 30 - "CurrentUser.java"
Cohesion: 0.08
Nodes (23): Activity, ActionReceiver, Context, Intent, Override, AlarmActivity, Bundle, Button (+15 more)

### Community 31 - "DeviceLookupPort"
Cohesion: 0.33
Nodes (5): DeviceLookupPort, Pageable, Service, Transactional, NotificationHistoryQueryService

### Community 32 - "NotificationDelivery"
Cohesion: 0.21
Nodes (10): DeliveryStatus, FAILED, SENT, Entity, Getter, NoArgsConstructor, Setter, Table (+2 more)

### Community 33 - "WebPushAdapter"
Cohesion: 0.31
Nodes (6): Component, Logger, ObjectMapper, Override, WebPushAdapter, WebPushPayload

### Community 34 - "manifest.json"
Cohesion: 0.20
Nodes (9): background_color, display, icons, id, name, scope, short_name, start_url (+1 more)

### Community 35 - "smoke_test.py"
Cohesion: 0.33
Nodes (5): call(), check(), drop(), make(), ping()

### Community 36 - "FcmAdapter.java"
Cohesion: 0.21
Nodes (5): NotificationDeliveryException, NotificationPort, FcmAdapter, Component, Override

### Community 37 - "CreateReminderUseCase"
Cohesion: 0.36
Nodes (5): CreateReminderUseCase, ApplicationEventPublisher, Service, Transactional, ReminderCreated

### Community 38 - "Jt"
Cohesion: 0.33
Nodes (6): Ae(), Ie(), Le(), O(), Re(), te()

### Community 39 - "m"
Cohesion: 0.31
Nodes (9): at(), be(), d(), m(), ve(), W(), xe(), ye() (+1 more)

### Community 40 - "e"
Cohesion: 0.20
Nodes (11): bi(), c(), e(), F(), hi(), p(), Pi(), q() (+3 more)

### Community 41 - "k"
Cohesion: 0.28
Nodes (9): G(), i(), k(), me(), Mi(), Oe(), Se(), ze() (+1 more)

### Community 42 - "RedisCacheConfig.java"
Cohesion: 0.48
Nodes (5): EnableCaching, RedisCacheManagerBuilderCustomizer, Bean, Configuration, RedisCacheConfig

### Community 43 - "DeviceNotFoundException"
Cohesion: 0.38
Nodes (3): DeviceNotFoundException, HttpStatus, Override

### Community 44 - "InvalidTimeWindowException"
Cohesion: 0.38
Nodes (3): InvalidTimeWindowException, HttpStatus, Override

### Community 45 - "RefreshTokenReuseDetectedException"
Cohesion: 0.26
Nodes (14): ConfigurationProperties, Data, Cookie, Cors, Geocoder, Geofence, Component, Jwt (+6 more)

### Community 46 - "UserNotFoundException"
Cohesion: 0.31
Nodes (6): ApplicationEventPublisher, PasswordEncoder, Service, Transactional, RegisterUseCase, UserRegistered

### Community 47 - "GeoUtil.java"
Cohesion: 0.14
Nodes (7): Bundle, Intent, MainActivity, FrameLayout, Uri, WebView, WindowInsets

### Community 48 - "OpenApiConfig.java"
Cohesion: 0.53
Nodes (4): OpenAPI, Bean, Configuration, OpenApiConfig

### Community 49 - "F"
Cohesion: 0.25
Nodes (8): h(), j(), Jt(), ke(), ne(), Qt(), s(), $t()

### Community 50 - "LocationTrackerApplicationTests.java"
Cohesion: 0.60
Nodes (3): SpringBootTest, Test, LocationTrackerApplicationTests

### Community 51 - "AsyncConfig.java"
Cohesion: 0.83
Nodes (3): EnableAsync, AsyncConfig, Configuration

### Community 52 - "SchedulingConfig.java"
Cohesion: 0.83
Nodes (3): EnableScheduling, Configuration, SchedulingConfig

### Community 53 - "DeliveryStatus"
Cohesion: 0.08
Nodes (15): Action, Alert, JSONObject, Alerts, Context, Bus, Context, JSONObject (+7 more)

### Community 54 - "Je"
Cohesion: 0.67
Nodes (4): Je(), ni(), oi(), si()

### Community 57 - "JwtService"
Cohesion: 0.14
Nodes (15): SecureRandom, ApplicationEventPublisher, PasswordEncoder, Service, Transactional, LoginUseCase, Service, Transactional (+7 more)

### Community 58 - "User"
Cohesion: 0.21
Nodes (10): Role, ADMIN, USER, Entity, Getter, NoArgsConstructor, Setter, SQLRestriction (+2 more)

### Community 59 - "RefreshTokenRepository"
Cohesion: 0.26
Nodes (8): Component, Logger, Scheduled, Transactional, RefreshTokenCleanupJob, Modifying, Query, RefreshTokenRepository

### Community 60 - "LoginUseCase"
Cohesion: 0.12
Nodes (19): ChangePasswordUseCase, PasswordEncoder, Service, Transactional, DeleteAccountUseCase, PasswordEncoder, Service, Transactional (+11 more)

### Community 61 - ".register"
Cohesion: 0.14
Nodes (12): BroadcastReceiver, Bundle, Context, Handler, Intent, LocationManager, Override, SuppressWarnings (+4 more)

### Community 62 - "DuplicateEmailException"
Cohesion: 0.38
Nodes (3): DuplicateEmailException, HttpStatus, Override

### Community 63 - "Store"
Cohesion: 0.14
Nodes (7): Context, Quiet, Context, JSONArray, JSONObject, Store, SharedPreferences

### Community 64 - "PingoBridge"
Cohesion: 0.14
Nodes (3): Context, JavascriptInterface, PingoBridge

### Community 65 - ".show"
Cohesion: 0.13
Nodes (3): Override, SuppressWarnings, ValueCallback

### Community 66 - "OsmGeocodeAdapter"
Cohesion: 0.18
Nodes (9): AfterEach, BeforeEach, HttpServer, Component, Logger, RestClient, OsmGeocodeAdapter, Test (+1 more)

### Community 67 - "OneFix"
Cohesion: 0.20
Nodes (9): Done, Bundle, Context, Handler, Location, LocationManager, Override, SuppressWarnings (+1 more)

### Community 68 - ".onReceive"
Cohesion: 0.36
Nodes (5): BootReceiver, Context, Intent, Override, BroadcastReceiver

### Community 70 - "Override"
Cohesion: 0.19
Nodes (6): AddItemUseCase, Service, Transactional, HttpStatus, Override, ReminderNotFoundException

### Community 71 - ".normalize"
Cohesion: 0.23
Nodes (3): Net, Test, NetTest

### Community 72 - "ToggleReminderUseCase"
Cohesion: 0.26
Nodes (6): AuditorAware, EnableJpaAuditing, Bean, Configuration, JpaAuditingConfig, CurrentUser

### Community 73 - "Compass"
Cohesion: 0.21
Nodes (7): Compass, Context, Override, Sensor, SensorEvent, SensorEventListener, SensorManager

### Community 74 - "RefreshCookieUtil"
Cohesion: 0.30
Nodes (5): HttpHeaders, ResponseCookie, Component, HttpServletRequest, RefreshCookieUtil

### Community 76 - ".words"
Cohesion: 0.29
Nodes (3): Eta, EtaTest, Test

### Community 77 - ".granted"
Cohesion: 0.35
Nodes (3): Context, JSONObject, Permissions

### Community 78 - "Converting Pingo to an Android App — Step-by-Step"
Cohesion: 0.15
Nodes (13): Converting Pingo to an Android App — Step-by-Step, Corrections (checked against the code), Step 1 — Scaffold the Android project, Step 2 — Generate the API client from the same source of truth, Step 3 — Auth, Step 4 — Background geofencing (the actual headline feature), Step 5 — Offline-first local store, Step 6 — Idempotent writes (+5 more)

### Community 79 - "SoftDeletable"
Cohesion: 0.24
Nodes (9): EntityListeners, Auditable, Getter, MappedSuperclass, Setter, Getter, MappedSuperclass, Setter (+1 more)

### Community 80 - "ReminderGeoQueryService.java"
Cohesion: 0.18
Nodes (10): 1. Before you start, 2. Server, once, 3. GitHub, once, 4. Check it, 5. Phone, Deploy Pingo on your own server, Everyday, If something fails (+2 more)

### Community 81 - ".onClick"
Cohesion: 0.27
Nodes (5): Override, SuppressWarnings, WatchTile, SuppressLint, TileService

### Community 82 - "Pingo Backend"
Cohesion: 0.40
Nodes (5): Android app, Build the APK, Use it in a browser instead, What it asks for, and why, What it does on its own

### Community 83 - "PublicConfigController"
Cohesion: 0.21
Nodes (8): GeocoderKind, MAPBOX, NONE, OSM, GetMapping, RequestMapping, RestController, PublicConfigController

### Community 84 - "Fix"
Cohesion: 0.29
Nodes (7): Auth flow the frontend must implement, Environment variables, pingo-web (frontend spec — not implemented), Recommended folder structure, Service worker responsibilities, Stack, What the backend deliberately does *not* give you

### Community 85 - "DeviceLookupPort"
Cohesion: 0.24
Nodes (5): ApplicationEventPublisher, Service, Transactional, RegisterDeviceUseCase, DeviceRegistered

### Community 86 - "GeocodeRouter"
Cohesion: 0.24
Nodes (6): Primary, GeocodeRouter, Component, Override, Override, SuppressWarnings

### Community 87 - "Voice"
Cohesion: 0.13
Nodes (14): AlarmPlayer, Context, Handler, Haptics, Context, Context, Handler, Voice (+6 more)

### Community 88 - "MapboxGeocodeAdapter"
Cohesion: 0.33
Nodes (5): SimpleClientHttpRequestFactory, Component, Logger, RestClient, MapboxGeocodeAdapter

### Community 89 - "RsaKeyConfig.java"
Cohesion: 0.42
Nodes (5): Bean, Configuration, KeyPair, Logger, RsaKeyConfig

### Community 90 - ".get"
Cohesion: 0.21
Nodes (8): Platform, ANDROID, IOS, WEB, PushProvider, FCM, WEB_PUSH, RegisterDeviceRequest

### Community 91 - "UserPurgeJob.java"
Cohesion: 0.39
Nodes (5): Component, Logger, Scheduled, Transactional, UserPurgeJob

### Community 93 - "AuthenticationFailedException"
Cohesion: 0.38
Nodes (3): AuthenticationFailedException, HttpStatus, Override

### Community 94 - "InvalidRadiusException"
Cohesion: 0.38
Nodes (3): InvalidRadiusException, HttpStatus, Override

### Community 95 - "InvalidRefreshTokenException"
Cohesion: 0.38
Nodes (3): InvalidRefreshTokenException, HttpStatus, Override

### Community 96 - "RefreshTokenReuseDetectedException"
Cohesion: 0.38
Nodes (3): HttpStatus, Override, RefreshTokenReuseDetectedException

### Community 97 - "RegistrationClosedException"
Cohesion: 0.38
Nodes (3): HttpStatus, Override, RegistrationClosedException

### Community 98 - "ReminderItemNotFoundException"
Cohesion: 0.38
Nodes (3): HttpStatus, Override, ReminderItemNotFoundException

### Community 99 - "TooManyItemsException"
Cohesion: 0.38
Nodes (3): HttpStatus, Override, TooManyItemsException

### Community 100 - "UserNotFoundException.java"
Cohesion: 0.38
Nodes (3): HttpStatus, Override, UserNotFoundException

### Community 101 - "WrongPasswordException"
Cohesion: 0.38
Nodes (3): HttpStatus, Override, WrongPasswordException

### Community 103 - ".nearest"
Cohesion: 0.29
Nodes (7): DeviceController, DeleteMapping, PostMapping, RequestMapping, ResponseEntity, RestController, DeviceResponse

### Community 104 - "gradlew"
Cohesion: 0.83
Nodes (3): gradlew script, die(), warn()

### Community 105 - "pingo-web/README.md"
Cohesion: 0.12
Nodes (14): API, Configuration, Credits and author, Deploy on your server, FAQ, Features, How it works, Known limits (+6 more)

### Community 106 - "5. Backend Architecture"
Cohesion: 0.50
Nodes (4): Install the Android app, Quick start, Run your own server, Try it on your computer

### Community 109 - "Fix"
Cohesion: 0.35
Nodes (3): Fix, JSONObject, Location

### Community 112 - "PushMessage"
Cohesion: 0.28
Nodes (3): ApplicationModuleListener, PushMessage, NotificationSent

### Community 113 - "ToggleReminderUseCase"
Cohesion: 0.36
Nodes (5): ApplicationEventPublisher, Service, Transactional, ToggleReminderUseCase, ReminderToggled

### Community 114 - "Device"
Cohesion: 0.52
Nodes (6): Device, Entity, Getter, NoArgsConstructor, Setter, Table

## Knowledge Gaps
- **122 isolated node(s):** `build-apk.sh script`, `ANDROID_HOME`, `setup.sh script`, `me.niteshh:location-tracker`, `make_env.sh script` (+117 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **11 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Page` connect `DeliveryStatus` to `NotificationDelivery`, `GeofenceCheckUseCase`, `GeoUtil.java`, `org.springframework.transaction.annotation.Transactional`, `ReminderRepository`, `DeviceLookupPort`?**
  _High betweenness centrality (0.187) - this node is a cross-community bridge._
- **Why does `PingoProperties` connect `RefreshTokenReuseDetectedException` to `RsaKeyConfig.java`, `WebPushAdapter`, `OsmGeocodeAdapter`, `Reminder`, `RefreshCookieUtil`, `org.springframework.context.annotation.Configuration`, `UserNotFoundException`, `GeofenceCheckUseCase`, `PublicConfigController`, `GeocodeRouter`, `MapboxGeocodeAdapter`, `JwtService`, `UserPurgeJob.java`, `PingoPropertiesTest`?**
  _High betweenness centrality (0.174) - this node is a cross-community bridge._
- **Why does `MainActivity` connect `GeoUtil.java` to `PingoBridge`, `.show`, `ShellBridge`, `Compass`, `.live`, `.granted`, `DeliveryStatus`, `CurrentUser.java`, `Store`?**
  _High betweenness centrality (0.174) - this node is a cross-community bridge._
- **What connects `build-apk.sh script`, `ANDROID_HOME`, `setup.sh script` to the rest of the system?**
  _122 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `TriggerStatus` be split into smaller, more focused modules?**
  _Cohesion score 0.05420353982300885 - nodes in this community are weakly interconnected._
- **Should `Reminder` be split into smaller, more focused modules?**
  _Cohesion score 0.10756302521008404 - nodes in this community are weakly interconnected._
- **Should `org.springframework.context.annotation.Configuration` be split into smaller, more focused modules?**
  _Cohesion score 0.05370843989769821 - nodes in this community are weakly interconnected._