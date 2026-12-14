# Graph Report - location-tracker  (2026-12-08)

## Corpus Check
- 156 files · ~35,246 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 1082 nodes · 2117 edges · 57 communities (52 shown, 5 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 113 edges (avg confidence: 0.75)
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

## God Nodes (most connected - your core abstractions)
1. `PingoProperties` - 44 edges
2. `Reminder` - 43 edges
3. `ReminderRepository` - 32 edges
4. `JwtService` - 22 edges
5. `Pingo — Location-Based Shopping & Task Reminder Platform` - 22 edges
6. `User` - 21 edges
7. `UserRepository` - 21 edges
8. `AlertRule` - 21 edges
9. `ReminderController` - 21 edges
10. `ReminderItem` - 20 edges

## Surprising Connections (you probably didn't know these)
- `render()` --indirect_call--> `a()`  [INFERRED]
  src/main/resources/static/app.js → src/main/resources/static/vendor/leaflet/leaflet.js
- `DeviceLookupService` --implements--> `DeviceLookupPort`  [EXTRACTED]
  src/main/java/me/niteshh/locationtracker/device/application/DeviceLookupService.java → src/main/java/me/niteshh/locationtracker/device/api/DeviceLookupPort.java
- `NotificationDispatchService` --references--> `DeviceLookupPort`  [EXTRACTED]
  src/main/java/me/niteshh/locationtracker/notification/application/NotificationDispatchService.java → src/main/java/me/niteshh/locationtracker/device/api/DeviceLookupPort.java
- `RedisDedupLockAdapter` --references--> `PingoProperties`  [EXTRACTED]
  src/main/java/me/niteshh/locationtracker/geofence/infrastructure/RedisDedupLockAdapter.java → src/main/java/me/niteshh/locationtracker/shared/config/PingoProperties.java
- `LoginUseCase` --references--> `UserRepository`  [EXTRACTED]
  src/main/java/me/niteshh/locationtracker/identity/application/LoginUseCase.java → src/main/java/me/niteshh/locationtracker/identity/infrastructure/UserRepository.java

## Import Cycles
- None detected.

## Communities (57 total, 5 thin omitted)

### Community 0 - "mvnw"
Cohesion: 0.33
Nodes (6): mvnw script, clean(), die(), exec_maven(), set_java_home(), verbose()

### Community 1 - "org.junit.jupiter.api.Test"
Cohesion: 0.53
Nodes (3): ApplicationModules, Test, ModularityTests

### Community 4 - "JwtService"
Cohesion: 0.05
Nodes (43): ResponseCookie, AuthResult, ApplicationEventPublisher, PasswordEncoder, Service, Transactional, RegisterUseCase, Component (+35 more)

### Community 5 - "TriggerStatus"
Cohesion: 0.11
Nodes (40): announce(), api(), ApiError, card(), change(), check(), compass(), csrfToken() (+32 more)

### Community 6 - "PingoProperties"
Cohesion: 0.06
Nodes (38): Claims, SecureRandom, ApplicationEventPublisher, PasswordEncoder, Service, Transactional, LoginUseCase, Service (+30 more)

### Community 7 - "org.springframework.http.HttpStatus"
Cohesion: 0.06
Nodes (28): ExceptionHandler, MethodArgumentNotValidException, RestControllerAdvice, AuthenticationFailedException, HttpStatus, Override, DomainException, HttpStatus (+20 more)

### Community 8 - "NotificationDispatchService.java"
Cohesion: 0.14
Nodes (10): ApplicationModuleListener, DeviceView, ApplicationEventPublisher, Component, Logger, NotificationDispatchService, NotificationPort, PushMessage (+2 more)

### Community 9 - "Reminder"
Cohesion: 0.06
Nodes (34): EntityListeners, Transactional, Component, Logger, Scheduled, Transactional, ReminderPurgeJob, Service (+26 more)

### Community 10 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.07
Nodes (36): ConfigurationProperties, CorsConfigurationSource, Data, EnableWebSecurity, FilterRegistrationBean, HttpSecurity, SecurityFilterChain, Cookie (+28 more)

### Community 11 - "Pingo — Location-Based Shopping & Task Reminder Platform"
Cohesion: 0.05
Nodes (37): 10. API Design, 11. Data Flow — Geofence Entry (End-to-End), 12. Security Considerations, 13. Scalability Considerations (While Staying a Monolith), 14. Offline / Mobile-Readiness, 15. Deployment Architecture, 16. Monitoring & Observability, 17. Recommended Folder Structure (+29 more)

### Community 12 - "DeviceController.java"
Cohesion: 0.07
Nodes (34): JpaRepository, DeviceLookupService, Override, Service, ApplicationEventPublisher, Service, Transactional, RegisterDeviceUseCase (+26 more)

### Community 13 - "org.springframework.data.domain.Pageable"
Cohesion: 0.11
Nodes (15): RestClient, LocationSearchPort, LocationSearchResult, Service, SearchLocationUseCase, Component, Logger, Override (+7 more)

### Community 14 - "GeofenceCheckUseCase"
Cohesion: 0.05
Nodes (36): GeofenceCheckUseCase, ApplicationEventPublisher, Service, Transactional, GeofenceTriggerResult, Entity, Getter, NoArgsConstructor (+28 more)

### Community 15 - "leaflet.js"
Cohesion: 0.07
Nodes (7): a(), Ci(), ei(), ii(), l(), ri(), x()

### Community 16 - "org.springframework.transaction.annotation.Transactional"
Cohesion: 0.13
Nodes (14): PatchMapping, CreateReminderCommand, CreateReminderRequest, ReminderItemRequest, ReminderItemResponse, ReminderItemUpdateRequest, DeleteMapping, GetMapping (+6 more)

### Community 17 - "ValidRadius"
Cohesion: 0.26
Nodes (9): Constraint, ConstraintValidator, ConstraintValidatorContext, Documented, Retention, Override, RadiusValidator, ValidRadius (+1 more)

### Community 18 - "Converting Pingo to an Android App — Step-by-Step"
Cohesion: 0.05
Nodes (38): Converting Pingo to an Android App — Step-by-Step, Corrections (checked against the code), Step 1 — Scaffold the Android project, Step 2 — Generate the API client from the same source of truth, Step 3 — Auth, Step 4 — Background geofencing (the actual headline feature), Step 5 — Offline-first local store, Step 6 — Idempotent writes (+30 more)

### Community 19 - "ReminderRepository"
Cohesion: 0.12
Nodes (17): AddItemUseCase, Service, Page, Pageable, Service, Transactional, ReminderQueryService, ApplicationEventPublisher (+9 more)

### Community 20 - "Reminder"
Cohesion: 0.14
Nodes (9): Entity, Getter, NoArgsConstructor, Point, Setter, SQLRestriction, Table, Reminder (+1 more)

### Community 21 - "jakarta.servlet.http.HttpServletRequest"
Cohesion: 0.19
Nodes (6): AlertRule, TriggerOn, ARRIVE, LEAVE, Test, ReminderAlertTest

### Community 22 - "JsonAuthEntryPoints.java"
Cohesion: 0.15
Nodes (18): AccessDeniedHandler, AuthenticationEntryPoint, OncePerRequestFilter, AccessDeniedException, AuthenticationException, Component, HttpServletRequest, HttpServletResponse (+10 more)

### Community 23 - "DeleteReminderUseCase.java"
Cohesion: 0.18
Nodes (8): DeleteReminderUseCase, ApplicationEventPublisher, Service, Transactional, ReminderDeleted, HttpStatus, Override, ReminderNotFoundException

### Community 28 - "UpdateReminderUseCase"
Cohesion: 0.20
Nodes (8): PutMapping, UpdateReminderCommand, ApplicationEventPublisher, Service, Transactional, UpdateReminderUseCase, UpdateReminderRequest, ReminderUpdated

### Community 29 - "NotificationController.java"
Cohesion: 0.21
Nodes (8): NotificationDeliveryResponse, GetMapping, Pageable, RequestMapping, RestController, NotificationController, Page, PageResponse

### Community 30 - "CurrentUser.java"
Cohesion: 0.26
Nodes (6): AuditorAware, EnableJpaAuditing, Bean, Configuration, JpaAuditingConfig, CurrentUser

### Community 31 - "DeviceLookupPort"
Cohesion: 0.33
Nodes (7): DeviceLookupPort, Page, Pageable, Service, Transactional, NotificationHistoryQueryService, NotificationDeliveryRepository

### Community 32 - "NotificationDelivery"
Cohesion: 0.31
Nodes (8): Entity, Getter, NoArgsConstructor, Setter, Table, NotificationDelivery, Page, Pageable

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
Cohesion: 0.28
Nodes (4): NotificationDeliveryException, FcmAdapter, Component, Override

### Community 37 - "CreateReminderUseCase"
Cohesion: 0.36
Nodes (5): CreateReminderUseCase, ApplicationEventPublisher, Service, Transactional, ReminderCreated

### Community 38 - "Jt"
Cohesion: 0.22
Nodes (9): Ae(), Ie(), Jt(), Le(), O(), Qt(), Re(), $t() (+1 more)

### Community 39 - "m"
Cohesion: 0.31
Nodes (9): at(), be(), d(), m(), ve(), W(), xe(), ye() (+1 more)

### Community 40 - "e"
Cohesion: 0.22
Nodes (9): bi(), c(), e(), hi(), Pi(), q(), Qe(), Ti() (+1 more)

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
Cohesion: 0.38
Nodes (3): HttpStatus, Override, RefreshTokenReuseDetectedException

### Community 46 - "UserNotFoundException"
Cohesion: 0.38
Nodes (3): HttpStatus, Override, UserNotFoundException

### Community 47 - "GeoUtil.java"
Cohesion: 0.47
Nodes (3): GeometryFactory, GeoUtil, Point

### Community 48 - "OpenApiConfig.java"
Cohesion: 0.53
Nodes (4): OpenAPI, Bean, Configuration, OpenApiConfig

### Community 49 - "F"
Cohesion: 0.33
Nodes (6): F(), h(), j(), ke(), ne(), s()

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
Cohesion: 0.50
Nodes (3): DeliveryStatus, FAILED, SENT

### Community 54 - "Je"
Cohesion: 0.67
Nodes (4): Je(), ni(), oi(), si()

## Knowledge Gaps
- **89 isolated node(s):** `me.niteshh:location-tracker`, `make_env.sh script`, `WEB`, `ANDROID`, `IOS` (+84 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **5 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `PingoProperties` connect `org.springframework.context.annotation.Configuration` to `WebPushAdapter`, `JwtService`, `PingoProperties`, `Reminder`, `org.springframework.data.domain.Pageable`, `GeofenceCheckUseCase`?**
  _High betweenness centrality (0.207) - this node is a cross-community bridge._
- **Why does `ReminderRepository` connect `ReminderRepository` to `CreateReminderUseCase`, `Reminder`, `DeviceController.java`, `GeofenceCheckUseCase`, `Reminder`, `DeleteReminderUseCase.java`, `UpdateReminderUseCase`?**
  _High betweenness centrality (0.125) - this node is a cross-community bridge._
- **Why does `Reminder` connect `Reminder` to `CreateReminderUseCase`, `Reminder`, `ReminderRepository`, `jakarta.servlet.http.HttpServletRequest`, `UpdateReminderUseCase`?**
  _High betweenness centrality (0.101) - this node is a cross-community bridge._
- **What connects `me.niteshh:location-tracker`, `make_env.sh script`, `WEB` to the rest of the system?**
  _89 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `JwtService` be split into smaller, more focused modules?**
  _Cohesion score 0.05387861084063616 - nodes in this community are weakly interconnected._
- **Should `TriggerStatus` be split into smaller, more focused modules?**
  _Cohesion score 0.10741971207087486 - nodes in this community are weakly interconnected._
- **Should `PingoProperties` be split into smaller, more focused modules?**
  _Cohesion score 0.05664568678267309 - nodes in this community are weakly interconnected._