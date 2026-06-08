# delivery-management — Claude Code Guide

## Project Overview
Delivery management system based on Spring Boot, multi-module Gradle, Java 17, PostgreSQL, Redis.

Root package: `io.github.mukesh.deliverymanagement`
Boot app: `app` module (only module with the Spring Boot plugin).

---

## Module Structure

```
settings.gradle modules (in dependency order):
  common          – shared base classes, filters, responses, exceptions, cache
  location        – Location entity (hub, terminal, source)
  product         – Product catalog
  user            – User entity + UserRole (ADMIN, DRIVER) + Redis cache to fetch User 
  driver          – Driver entity (linked to User) + Redis cache to fetch Driver  
  vehicle         – Vehicle entity
  shift           – Shift scheduling (driver + vehicle + date/time)
  inventory       – Inventory per location/product
  allocation      – Inventory allocation to a shift
  order           – Delivery order (attached to a shift + location)
  gps             – GPS ping buffer (Redis) + Quartz flush job
  auth            – Sign-in/sign-out, RoleCheckFilter (depends on :user)
  consignment     – Route, DriverAssignment, Trip, AvailableDriverService
  app             – Boot entry point, Flyway migrations, PostgreSQL
```

### Module dependency rules
- `common` uses `api` scope → all modules that depend on `:common` inherit Spring Web, JPA, Redis, Validation, Jackson, spring-security-crypto automatically.
- No module may depend on `app`.
- `auth` depends on `:common` + `:user` (it needs UserCacheService for RoleCheckFilter).
- Cross-module dependencies are declared in each module's `build.gradle`.

---

## Package Structure (per module)

Each module organises its source into five sub-packages plus an optional root-level utility:

```
io.github.mukesh.deliverymanagement.<module>/
  models/       – JPA entities and enums
  persistence/  – Repository, Persistence interface, PersistenceImpl
  service/      – @Service classes
  controller/   – @RestController classes
  dto/          – DTO records
  (root)        – Utility/Helper classes shared across the module (e.g. XUtils.java, XHelper.java)
```

Example for the `driver` module:
```
driver/
  models/
    Driver.java               (@Entity, extends BaseEntity)
    DriverStatus.java         (enum)
  persistence/
    DriverRepository.java     (extends JpaRepository<Driver, Long>)
    DriverPersistence.java    (interface)
    DriverPersistenceImpl.java(@Repository implements DriverPersistence)
  service/
    DriverService.java        (@Service)
  controller/
    DriverController.java     (@RestController)
  dto/
    DriverDto.java            (record)
  DriverUtils.java            (static helpers — root package, only if needed)
```

---

## Architecture (per module)

Every domain module follows this stack:

```
controller/XController         (@RestController — HTTP, calls XService, returns dto/XDto)
      ↓
service/XService               (@Service — business logic, calls XPersistence)
      ↓
persistence/XPersistenceImpl   (@Repository — implements XPersistence, delegates to XRepository)
      ↓
persistence/XPersistence       (interface — domain API)
      ↓
persistence/XRepository        (JpaRepository<X, Long>)
```

### When adding a new module
1. Create `build.gradle` with `implementation project(':common')` + any dependent module.
2. Add `include 'module_name'` to `settings.gradle`.
3. Add `implementation project(':module_name')` to `app/build.gradle`.
4. Follow the package structure and architecture above.

---

## Entity Rules

All entities live in `models/` and extend `BaseEntity` (`common` module):
```java
// Provides: Long id (auto-increment), Instant createdAt, Instant updatedAt
public class MyEntity extends BaseEntity { ... }
```

- Use `@ManyToOne(fetch = FetchType.LAZY)` for all relations.
- Mutations go through domain methods on the entity (e.g. `shift.assignVehicle(v)`), not setters.
- No Lombok on entities — write explicit getters + domain methods.
- Enums stored as `@Enumerated(EnumType.STRING)` and placed in `models/` alongside the entity they belong to.

---

## Persistence Interface Pattern (persistence/ package)

```java
public interface DriverPersistence {
    Page<Driver> findAll(Pageable pageable);   // paginated list of records
    Optional<Driver> findById(Long id);        // find resource by id
    boolean existsByLicenseNumber(String n);   // find records based on custom field
    Driver save(Driver driver);                // save record in DB
}
```

`JpaRepository` already has `findAll(Pageable)` — no custom query needed in the repository for basic listing.

For derived `findBy*` with pagination, add to the repository interface:
```java
Page<Shift> findByDriverId(Long driverId, Pageable pageable);
```
Spring Data generates the implementation automatically.

---

## Controller Rules (controller/ package)

### Base classes (in `common`)

`AuthenticatedApiController`  ->  Any authenticated user (`/api`)

`AdminApiController extends AuthenticatedApiController` and adds `/admin` prefix via `@RequestMapping("/admin")`. It also enforces admin access on every handler via a `@ModelAttribute void validateAdmin(HttpServletRequest)` method that calls `assertAdmin(request)` — no per-method check needed.
`AdminApiController` ->  Reserved for APIs where all exposed operations are intended for administrative users (`/api/admin`)

### Fully-admin controllers
Extend `AdminApiController` — no per-method check needed:
```java
@RestController
@RequestMapping("/users")
public class UserController extends AdminApiController { ... }
// Maps to /api/admin/users
```

### Mixed controllers (GET open, POST/PUT admin-only)
Extend `AuthenticatedApiController`, call `assertAdmin(request)` at the top of write methods:
```java
@RestController
@RequestMapping("/drivers")
public class DriverController extends AuthenticatedApiController {

    @GetMapping           // open to all authenticated
    public ResponseEntity<ApiResponse<PagedResponse<Driver>>> findAll(...) { ... }

    @PostMapping          // admin only
    public ResponseEntity<ApiResponse<Driver>> create(HttpServletRequest request, ...) {
        assertAdmin(request);   // throws ForbiddenException → 403
        ...
    }
}
```

### Helpers available in all controllers (from `AuthenticatedApiController`)
```java
currentUserId(request)   // Fetch user from API request (type : long).
currentUserRole(request) // Fetch role of current user from API request ( type : String -> "ADMIN" or "DRIVER")
isAdmin(request)         // Check current user has ADMIN privilege (type : boolean)
assertAdmin(request)     // → void, throws ForbiddenException if current user is not ADMIN
```

---

## Pagination

All list endpoints accept `pageNumber` and `pageSize` as query params. 
Convert it to `Pageable` in the controller and use it in service and persistence use Spring Data's `Page<T>` / `Pageable`.

```java
// Controller
@GetMapping
public ResponseEntity<ApiResponse<PagedResponse<Driver>>> findAll(
        @RequestParam(defaultValue = "0")  int pageNumber,
        @RequestParam(defaultValue = "10") int pageSize) {
    Pageable pageable = PageRequest.of(pageNumber, pageSize);
    return ResponseEntity.ok(ApiResponse.ok(PagedResponse.of(driverService.findAll(pageable))));
}

// Service
public Page<Driver> findAll(Pageable pageable) {
    return driverPersistence.findAll(pageable);
}

// Persistence interface
Page<Driver> findAll(Pageable pageable);

// PersistenceImpl
public Page<Driver> findAll(Pageable pageable) {
    return driverRepository.findAll(pageable);
}
```

Default page size: **10 records**.

---

## API Response Shape

### Single resource
```json
{ "success": true, "message": "Success", "data": { ... } }
```

### Paginated list
```json
{
  "success": true,
  "message": "Success",
  "data": {
    "content": [...],
    "totalElements": 100,
    "totalPages": 10,
    "page": 0,
    "size": 10
  }
}
```

### Error
```json
{ "success": false, "message": "Error description" }
```

### Factory methods on `ApiResponse<T>`
```java
ApiResponse.ok(data)
ApiResponse.ok(message, data)
ApiResponse.created(data)       // use for 201 responses
ApiResponse.error(message)
PagedResponse.of(page)          // wraps Spring Data Page<T>
```

---

## DTOs (dto/ package)

Use Java **records** (not classes) for all DTOs — immutable, Jackson-compatible since 2.12+:
```java
// driver/dto/DriverDto.java
public record DriverDto(Long id, String name, String phone) {}
```

---

## Authentication 

### Filter chain (both in Spring `@Component`, ordered)
1. **`AuthFilter` in (`common`) module — validates `X-User-Id` header is present and numeric; 
                                          stores `Long userId` in `request.setAttribute("currentUserId", ...)`.
2. **`RoleCheckFilter` in (`auth`) module — resolves `UserCacheDto` via `UserCacheService.get(userId)`; 
                                            stores role string in `request.setAttribute("currentUserRole", ...)`; 
                                             returns **403** for any `/api/admin/**` path when role ≠ `ADMIN`.


### Sign-in flow
`POST /signin` unauthenticated routes → returns `X-User-Id` + `role` in response body.
All subsequent requests must include `X-User-Id: <id>` header.

### UserRole enum
```java
public enum UserRole { ADMIN, DRIVER }
```

### Redis user cache
`UserCacheService.get(Long userId)` — 30-minute TTL, auto-loads from DB on miss. Used by `RoleCheckFilter`.

---

## Exception Handling

`GlobalExceptionHandler` (`@RestControllerAdvice` in `common`) handles:
- `ResourceNotFoundException` → HTTP 404
- `ForbiddenException` → HTTP 403

Throw these from services/controllers — never catch and swallow.

```java
throw new ResourceNotFoundException("Driver", id); 
throw new ForbiddenException(); // message: "Admin access required"
```

`ResponseStatusException` is also used directly in services for CONFLICT (409) and BAD_REQUEST (400) cases.

---

## Key Patterns to Follow

### Adding a new domain module (e.g. `hub`)
```
hub/
  build.gradle
  src/main/java/io/github/mukesh/deliverymanagement/hub/
    models/
      Hub.java                      (@Entity, extends BaseEntity)
      HubStatus.java                (enum)
    persistence/
      HubRepository.java            (extends JpaRepository<Hub, Long>)
      HubPersistence.java           (interface)
      HubPersistenceImpl.java       (@Repository implements HubPersistence)
    service/
      HubService.java               (@Service)
    controller/
      HubController.java            (@RestController extends AuthenticatedApiController)
    dto/
      HubDto.java                   (record)
    HubUtils.java                   (static helpers — root package, only if needed)
```

### Adding a paginated findBy* endpoint
1. `persistence/` Repository: `Page<X> findByDriverId(Long id, Pageable p);` (Spring Data derives query)
2. `persistence/` Persistence interface: same signature
3. `persistence/` PersistenceImpl: `return repository.findByDriverId(id, p);`
4. `service/` Service: `Page<X> findByDriverId(Long id, Pageable p) { return persistence.findByDriverId(id, p); }`
5. `controller/` Controller: accept `int pageNumber, int pageSize`, build `PageRequest.of(pageNumber, pageSize)`
6. **Keep the non-paginated `List<X> findByY(id)` in the Persistence interface** if it is used internally by another service.

### Internal vs API list methods
- If a `findByX` result is consumed internally (e.g. `InventoryPersistence.findByLocationId` used in `OrderService`), keep the `List<>` version and add the `Page<>` version alongside.
- Never remove a method that is called by another service — check cross-module usages with grep before changing signatures.

### DELETE endpoint pattern
Every resource exposes `DELETE /{id}` (admin-only). The full stack for delete:

```java
// Persistence interface
void delete(Long id);

// PersistenceImpl
@Override
public void delete(Long id) { xRepository.deleteById(id); }

// Service — load first to return 404 if not found
@Transactional
public void delete(Long id) {
    findById(id);           // throws ResourceNotFoundException if absent
    xPersistence.delete(id);
}

// Controller — admin-only, returns 200 with confirmation message
@DeleteMapping("/{id}")
public ResponseEntity<ApiResponse<Void>> delete(HttpServletRequest request, @PathVariable Long id) {
    assertAdmin(request);
    xService.delete(id);
    return ResponseEntity.ok(ApiResponse.ok("X deleted", null));
}
```

For controllers that extend `AdminApiController` (e.g. `UserController`), omit `HttpServletRequest` and `assertAdmin` — the filter already enforces admin access on every route.

---

### Cross-module data access — always use the Service, never the Persistence
When a service in module A needs data owned by module B, inject module B's **Service**, not its Persistence or Repository. Only a module's own persistence layer may be accessed directly within that module.

```java
// CORRECT — OrderService (order module) fetches a Shift via ShiftService
@Autowired private ShiftService shiftService;
Shift shift = shiftService.findById(shiftId);  // goes through shift module's service layer

// WRONG — bypasses shift module's service layer entirely
@Autowired private ShiftPersistence shiftPersistence;  // do NOT inject another module's persistence
Shift shift = shiftPersistence.findById(shiftId).orElseThrow(...);
```

This keeps transaction boundaries, caching, and business rules inside the owning module.

---

## GPS Module
- `POST /api/gps/location` — drivers post pings; buffered in Redis, not written to DB immediately.
- A Quartz job flushes the Redis buffer to PostgreSQL every 5 minutes.
- `GET /api/gps/fleet/status` — reads current positions from Redis (no DB hit).

---

## Shift / Driver Availability Logic
- Drivers are associated with a hub location. They must return to their hub within 3 days.
- Driver availability for a route leg comes from two pools:
  1. Hub-assigned drivers whose previous day had no trip (rest day = no `Trip` record for that date).
  2. Drivers from any hub whose last `Trip.toLocation` is the current hub (transit drivers).
- `Trip` entity (`consignment` module) tracks one driver executing one route leg on one date. Fields: `route`, `driver`, `fromLocation`, `toLocation`, `tripDate`, `TripStatus`, `shift` (nullable).
- `AvailableDriverService` in `consignment` computes per-leg driver availability for `GET /api/routes/{id}/drivers`.

---

## Flyway Migrations
All SQL migrations live in `app/src/main/resources/db/migration/` and follow `V{n}__{description}.sql` naming. The `app` module is the only one that runs Flyway.

---

## What Is Pending / Not Yet Implemented
- **Pagination**: mid-implementation — controller layer uses `pageNumber` + `pageSize` params; service/persistence layers use `Page<T>` / `Pageable`. Not all modules are complete yet.
- **DTO mapping**: currently using static `from(Entity)` factory methods. MapStruct or a dedicated mapper class is planned for future.
- **TripService / TripController**: `Trip` entity and repository exist in `consignment`, but no CRUD layer yet.
- **`ShiftStatus.OFF`**: rest day is currently inferred (no Trip record for that date), not a first-class field.
