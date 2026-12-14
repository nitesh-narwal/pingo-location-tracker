# Graph Report - location-tracker  (2026-08-08)

## Corpus Check
- 143 files · ~23,884 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 692 nodes · 1775 edges · 29 communities (22 shown, 7 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 82 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- mvnw
- org.junit.jupiter.api.Test
- LocationTrackerApplication
- me.niteshh:location-tracker
- org.springframework.context.ApplicationEventPublisher
- RefreshTokenRepository
- PingoProperties
- org.springframework.stereotype.Component
- NotificationDispatchService.java
- User
- org.springframework.context.annotation.Configuration
- Pingo — Location-Based Shopping & Task Reminder Platform
- DeviceController.java
- org.springframework.data.domain.Pageable
- GeofenceCheckUseCase
- RefreshToken
- org.springframework.transaction.annotation.Transactional
- ReminderController.java
- Full endpoint contract
- JwtService
- AuthResult
- .refresh
- UserRepository
- .register
- CLAUDE.md
- LoginUseCase.java

## God Nodes (most connected - your core abstractions)
1. `PingoProperties` - 43 edges
2. `Reminder` - 36 edges
3. `ReminderRepository` - 32 edges
4. `User` - 24 edges
5. `ReminderItem` - 24 edges
6. `JwtService` - 22 edges
7. `Pingo — Location-Based Shopping & Task Reminder Platform` - 22 edges
8. `UserRepository` - 21 edges
9. `ReminderController` - 21 edges
10. `Device` - 20 edges

## Surprising Connections (you probably didn't know these)
- `DeviceLookupService` --implements--> `DeviceLookupPort`  [EXTRACTED]
  src/main/java/me/niteshh/locationtracker/device/application/DeviceLookupService.java → src/main/java/me/niteshh/locationtracker/device/api/DeviceLookupPort.java
- `NotificationHistoryQueryService` --references--> `DeviceLookupPort`  [EXTRACTED]
  src/main/java/me/niteshh/locationtracker/notification/application/NotificationHistoryQueryService.java → src/main/java/me/niteshh/locationtracker/device/api/DeviceLookupPort.java
- `DeviceLookupService` --references--> `DeviceRepository`  [EXTRACTED]
  src/main/java/me/niteshh/locationtracker/device/application/DeviceLookupService.java → src/main/java/me/niteshh/locationtracker/device/infrastructure/DeviceRepository.java
- `Device` --references--> `Platform`  [EXTRACTED]
  src/main/java/me/niteshh/locationtracker/device/domain/Device.java → src/main/java/me/niteshh/locationtracker/device/domain/Platform.java
- `Device` --references--> `PushProvider`  [EXTRACTED]
  src/main/java/me/niteshh/locationtracker/device/domain/Device.java → src/main/java/me/niteshh/locationtracker/device/domain/PushProvider.java

## Import Cycles
- None detected.

## Communities (29 total, 7 thin omitted)

### Community 0 - "mvnw"
Cohesion: 0.33
Nodes (6): mvnw script, clean(), die(), exec_maven(), set_java_home(), verbose()

### Community 1 - "org.junit.jupiter.api.Test"
Cohesion: 0.31
Nodes (5): org.junit.jupiter.api.Test, org.springframework.boot.test.context.SpringBootTest, org.springframework.modulith.core.ApplicationModules, LocationTrackerApplicationTests, ModularityTests

### Community 4 - "org.springframework.context.ApplicationEventPublisher"
Cohesion: 0.33
Nodes (7): org.springframework.context.ApplicationEventPublisher, org.springframework.security.crypto.password.PasswordEncoder, LoginUseCase, RefreshTokenUseCase, RegisterUseCase, AuthController, UserRegistered

### Community 5 - "RefreshTokenRepository"
Cohesion: 0.25
Nodes (4): org.springframework.data.jpa.repository.Modifying, org.springframework.data.jpa.repository.Query, RefreshTokenCleanupJob, RefreshTokenRepository

### Community 6 - "PingoProperties"
Cohesion: 0.08
Nodes (24): java.security.KeyPair, lombok.Data, org.slf4j.Logger, org.springframework.boot.context.properties.ConfigurationProperties, org.springframework.web.client.RestClient, Override, WebPushAdapter, WebPushPayload (+16 more)

### Community 7 - "org.springframework.stereotype.Component"
Cohesion: 0.06
Nodes (38): com.fasterxml.jackson.databind.ObjectMapper, jakarta.servlet.FilterChain, jakarta.servlet.http.HttpServletRequest, jakarta.servlet.http.HttpServletResponse, org.springframework.http.HttpStatus, org.springframework.http.ResponseEntity, org.springframework.security.access.AccessDeniedException, org.springframework.security.core.AuthenticationException (+30 more)

### Community 8 - "NotificationDispatchService.java"
Cohesion: 0.11
Nodes (12): org.springframework.scheduling.annotation.Async, org.springframework.transaction.event.TransactionalEventListener, DeviceLookupPort, DeviceView, NotificationDispatchService, NotificationDeliveryException, NotificationPort, PushMessage (+4 more)

### Community 9 - "User"
Cohesion: 0.09
Nodes (33): jakarta.persistence.Entity, jakarta.persistence.EntityListeners, jakarta.persistence.MappedSuperclass, jakarta.persistence.Table, jakarta.validation.ConstraintValidator, jakarta.validation.ConstraintValidatorContext, lombok.Getter, lombok.NoArgsConstructor (+25 more)

### Community 10 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.09
Nodes (24): FilterRegistrationBean, io.swagger.v3.oas.models.OpenAPI, OpenAPI, org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer, org.springframework.boot.web.servlet.FilterRegistrationBean, org.springframework.cache.annotation.EnableCaching, org.springframework.context.annotation.Bean, org.springframework.context.annotation.Configuration (+16 more)

### Community 11 - "Pingo — Location-Based Shopping & Task Reminder Platform"
Cohesion: 0.05
Nodes (37): 10. API Design, 11. Data Flow — Geofence Entry (End-to-End), 12. Security Considerations, 13. Scalability Considerations (While Staying a Monolith), 14. Offline / Mobile-Readiness, 15. Deployment Architecture, 16. Monitoring & Observability, 17. Recommended Folder Structure (+29 more)

### Community 12 - "DeviceController.java"
Cohesion: 0.08
Nodes (17): Override, RegisterDeviceUseCase, UnregisterDeviceUseCase, DeviceRegistered, Platform, ANDROID, IOS, WEB (+9 more)

### Community 13 - "org.springframework.data.domain.Pageable"
Cohesion: 0.10
Nodes (15): org.springframework.data.domain.Page, org.springframework.data.domain.Pageable, org.springframework.data.jpa.repository.JpaRepository, org.springframework.web.bind.annotation.GetMapping, org.springframework.web.bind.annotation.RequestMapping, org.springframework.web.bind.annotation.RestController, NotificationHistoryQueryService, NotificationDeliveryRepository (+7 more)

### Community 14 - "GeofenceCheckUseCase"
Cohesion: 0.10
Nodes (12): org.springframework.data.redis.core.StringRedisTemplate, GeofenceCheckUseCase, GeofenceTriggerRecorder, GeofenceTriggerResult, GeofenceEntered, RedisDedupLockAdapter, ReminderTriggerRepository, GeofenceCheckRequest (+4 more)

### Community 16 - "org.springframework.transaction.annotation.Transactional"
Cohesion: 0.06
Nodes (28): org.springframework.cache.annotation.Cacheable, org.springframework.cache.annotation.CacheEvict, org.springframework.stereotype.Service, org.springframework.transaction.annotation.Transactional, DeviceLookupService, AddItemUseCase, CreateReminderUseCase, DeleteReminderUseCase (+20 more)

### Community 17 - "ReminderController.java"
Cohesion: 0.10
Nodes (18): jakarta.validation.Constraint, java.lang.annotation.Documented, java.lang.annotation.Retention, java.lang.annotation.Target, org.springframework.web.bind.annotation.DeleteMapping, org.springframework.web.bind.annotation.PatchMapping, org.springframework.web.bind.annotation.PostMapping, org.springframework.web.bind.annotation.PutMapping (+10 more)

### Community 18 - "Full endpoint contract"
Cohesion: 0.08
Nodes (22): Auth, Auth flow the frontend must implement, Devices (Web Push subscription), Environment variables, Full endpoint contract, Geofence check (the web-side reconciliation call), Location search (server-side Mapbox proxy), Notification history (+14 more)

### Community 19 - "JwtService"
Cohesion: 0.27
Nodes (5): io.jsonwebtoken.Claims, java.security.SecureRandom, LogoutUseCase, SuppressWarnings, JwtService

### Community 20 - "AuthResult"
Cohesion: 0.27
Nodes (3): AuthResult, AuthResponse, LoginRequest

### Community 22 - "UserRepository"
Cohesion: 0.36
Nodes (4): org.springframework.scheduling.annotation.Scheduled, UserPurgeJob, UserRepository, UserController

## Knowledge Gaps
- **58 isolated node(s):** `me.niteshh:location-tracker`, `WEB`, `ANDROID`, `IOS`, `WEB_PUSH` (+53 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **7 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `PingoProperties` connect `PingoProperties` to `org.springframework.context.ApplicationEventPublisher`, `org.springframework.stereotype.Component`, `NotificationDispatchService.java`, `org.springframework.context.annotation.Configuration`, `GeofenceCheckUseCase`, `org.springframework.transaction.annotation.Transactional`, `JwtService`, `UserRepository`, `LoginUseCase.java`?**
  _High betweenness centrality (0.095) - this node is a cross-community bridge._
- **Why does `User` connect `User` to `org.springframework.context.ApplicationEventPublisher`, `RefreshTokenRepository`, `org.springframework.stereotype.Component`, `org.springframework.data.domain.Pageable`, `RefreshToken`, `AuthResult`, `UserRepository`, `.register`, `LoginUseCase.java`?**
  _High betweenness centrality (0.041) - this node is a cross-community bridge._
- **Why does `Reminder` connect `org.springframework.transaction.annotation.Transactional` to `User`, `org.springframework.data.domain.Pageable`, `ReminderController.java`?**
  _High betweenness centrality (0.038) - this node is a cross-community bridge._
- **What connects `me.niteshh:location-tracker`, `WEB`, `ANDROID` to the rest of the system?**
  _58 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PingoProperties` be split into smaller, more focused modules?**
  _Cohesion score 0.07676767676767676 - nodes in this community are weakly interconnected._
- **Should `org.springframework.stereotype.Component` be split into smaller, more focused modules?**
  _Cohesion score 0.05510388437217705 - nodes in this community are weakly interconnected._
- **Should `NotificationDispatchService.java` be split into smaller, more focused modules?**
  _Cohesion score 0.10756302521008404 - nodes in this community are weakly interconnected._