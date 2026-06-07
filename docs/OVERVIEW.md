# Delivery Management System — Product Overview

A Spring Boot multi-module system for scheduling and tracking fuel delivery from source depots through relay hubs to destination terminals. It manages drivers, vehicles, routes, inventory, and orders end-to-end.

**Stack:** Java 17 · Spring Boot · PostgreSQL · Redis · Quartz · Gradle multi-module  
**Root package:** `io.github.mukesh.deliverymanagement`

---

## Architecture & Cross-Cutting Decisions

### Multi-Module Gradle
Each domain owns its entities, persistence, service, and controller. Module boundaries prevent accidental cross-cutting — `OrderService` cannot call `AllocationRepository` unless the build explicitly declares the dependency. This caught several coupling issues early.

**Rule:** Cross-module data access always goes through the owning module's `Service`, never its `Persistence` or `Repository`. This preserves transaction boundaries and caching inside the owning module.

**Trade-off:** Multi-project Gradle builds are slower to configure than a single module. Justified here because the domain boundaries are stable and the fleet sub-domains are genuinely independent.

### Entity Design — No Lombok, No Setters
All JPA entities use explicit getters and domain methods only. No `@Setter`, no Lombok `@Data`. Mutations go through named methods (`shift.assignVehicle(v)`, `order.start()`, `allocation.markLoaded()`). Domain methods encode legal state transitions and enforce invariants. Lombok `@Data` on JPA entities also causes well-known `equals`/`hashCode` pitfalls with lazy-loaded collections.

### All Relations: `FetchType.LAZY`
Every `@ManyToOne` uses `FetchType.LAZY`. Eager loading leads to N+1 queries and over-fetching; lazy loading forces the service layer to be explicit about what it needs. Tests use mocks or `ReflectionTestUtils.setField` to avoid `LazyInitializationException` outside a transaction.

### Application-Level JOINs
The service layer assembles related data through multiple single-table queries rather than SQL JOINs. The module boundary rule (each repository only touches its own table) makes cross-module DB JOINs impossible without coupling modules at the persistence layer. Application-level composition respects the boundary.

**Trade-off:** Acceptable at current fleet scale. At large scale, the N+1 pattern will surface as latency. Mitigation options: Redis caching per entity, CQRS read-side, or a cross-module analytics module with a denormalised schema.

### DTO Strategy — Static `from()` Factory Methods
DTOs are Java records. Mapping from entity to DTO uses a static `from(Entity)` method on the record. No annotation processing, no MapStruct, no separate mapper class. Trade-off: as DTOs grow, mapping logic scattered across records becomes harder to test systematically. MapStruct is the planned next step.

### Testing Strategy
Unit tests per module — service, controller, and persistence each have a test class. All external dependencies are mocked with Mockito (`@ExtendWith(MockitoExtension.class)` strict mode). `UnnecessaryStubbingException` is enabled by default — unused stubs fail tests, keeping mocks honest.

Integration tests (real DB via Testcontainers) live only in the `app` module. Domain module tests are fast with no infrastructure dependency.

---

## Domain Assumptions (Business Rules)

- **Fuel delivery model:** Deliveries are long-haul from a fixed SOURCE to a fixed TERMINAL, relayed through a HUB. Every order maps to a route defined by these three points.
- **Multi-day threshold:** Routes > 500 km are multi-day. Maximum span is 2 days. Leg 1 (day 1): Source → Hub. Leg 2 (day 2): Hub → Terminal.
- **Driver hub and return constraint:** Each driver has a home hub (`hubLocationId`). After a delivery, the driver must return to their hub within 3 days. This bounds the transit-driver pool and prevents drivers drifting to distant hubs indefinitely.
- **Working pattern:** Each driver works 8-hour shifts with 2 days off per week. Shifts are bulk-populated at month start. A missing Shift record is the authoritative off-day signal.
- **Inventory timing:** Stock is consumed (reserved) at dispatch, not at physical loading. On failure, all allocations are returned and stock is restocked.

---

## Pending / Known Gaps

### Domain / API

- **Trip HTTP API:** `Trip` entity and repository are fully implemented — trips are created by `DispatchService` and queried by `DriverLocationService`. No admin-facing CRUD exists yet. A future `TripController` would expose `GET /api/trips`, `GET /api/trips/{id}`, and `POST /api/trips/{id}/cancel`.

- **`hub_location_id` FK constraint:** `drivers.hub_location_id` has no DB foreign key to `locations`. A location can be deleted while drivers still reference it, silently breaking dispatch. Add `ON DELETE RESTRICT` in a future migration once all driver rows have valid location IDs.

### Infrastructure / Phase 2

- **Queue-based dispatch:** `POST /api/orders` currently dispatches synchronously in the same HTTP request. Phase 2: publish order ID to a queue (Kafka or SQS), return `202 Accepted`, dispatch asynchronously.

- **Session token authentication:** Clients pass the raw `X-User-Id` integer and the server trusts it. Phase 2: issue a signed token (HMAC or JWT) at sign-in; require it on all subsequent requests. Change is confined to the `auth` module.

- **Database connection pool tuning:** HikariCP is on its default settings (10 connections). At fleet scale — concurrent driver apps posting pings, admins dispatching orders, and the Quartz flush job — the default pool will saturate. Set size based on `(core_count * 2) + effective_spindle_count` in `application.properties`.

- **Database indexes:** FK columns (`driver_id`, `shift_id`, `order_id`, `location_id`, `status`) are queried heavily but have no explicit indexes beyond the primary key. An index analysis pass + Flyway migration should precede production load testing.

- **Tracking flush error handling:** `TrackingFlushJob` has no retry logic. A DB outage during a flush silently discards all buffered pings for that window. A dead-letter key (write failed pings to a fallback Redis key, retry next cycle) would improve durability.

- **Inventory reconciliation job:** `inventory.quantity_gallons` can drift from the sum of `inventory_transaction` rows if rows are manually patched. A scheduled reconciliation job comparing the two should be added before production.

- **OrderService cache:** `OrderService.findById` hits the DB on every call. A Redis cache (short TTL, same pattern as `UserCacheService`) would reduce read load on the hot path.

- **API rate limiting:** No rate limiting exists. A buggy driver app could flood `POST /api/tracking/location` and exhaust the Redis connection pool. Add per-`X-User-Id` rate limiting (Spring filter or API gateway) before external exposure.

---

## Part 1 — Core Modules

These modules form the mandatory skeleton. Removing any of them breaks the primary delivery workflow.

---

### 1. Authentication — `auth`

Stateless sign-in using email + password. After sign-in, the client passes `X-User-Id: <id>` on every subsequent request. Two Spring filters enforce identity and role on every request:

1. `AuthFilter` (`common`) — validates `X-User-Id` is present and numeric; stores `userId` in the request attribute.
2. `RoleCheckFilter` (`auth`) — loads `UserCacheDto` from Redis (30-minute TTL); stores role string; blocks `/api/admin/**` for non-admins with 403.

**Phase 1 trade-off:** Any caller who knows a valid user ID can impersonate them. Acceptable for an internal operations platform. Phase 2 will issue a signed token (HMAC or JWT) from the `auth` module without touching any other module.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/signin` | None | Validate email + password. Returns `{ X-User-Id, role }`. |
| POST | `/signout` | Any | Stub — invalidates session when token auth is introduced. |

---

### 2. User Management — `user` · `/api/admin/users`

Admin-only. A user account must exist before a driver can be onboarded. Role is either `ADMIN` or `DRIVER`.

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/admin/users` | Paginated list |
| GET | `/api/admin/users/{id}` | Fetch single user |
| POST | `/api/admin/users` | Create account (`email`, `password`, `role`) |
| DELETE | `/api/admin/users/{id}` | Delete user |

---

### 3. Location Management — `location` · `/api/locations`

Defines all physical nodes in the network. Three types: `SOURCE` (fuel depot / warehouse), `HUB` (mid-route relay stop), `TERMINAL` (final delivery destination). Latitude and longitude are required for haversine distance calculations and driver availability logic.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/locations` | Any | Paginated list |
| GET | `/api/locations/{id}` | Any | Fetch single location |
| POST | `/api/locations` | Admin | Create location |
| PUT | `/api/locations/{id}` | Admin | Update location |
| DELETE | `/api/locations/{id}` | Admin | Delete location |

---

### 4. Driver Management — `driver` · `/api/drivers`

Each driver links 1-to-1 with a user account and is assigned a home hub (`hubLocationId`). The hub is the key input to the two-tier dispatch algorithm — Tier 1 prefers drivers whose hub matches the leg's destination.

**Design note — `hub_location_id` soft reference:** This column stores a `locations.id` value with no database FK constraint. The column was added in V8 to unblock the availability algorithm; a full FK with back-fill migration would have been blocking. Known risk: deleting a hub location while drivers still reference it silently breaks dispatch. A `REFERENCES locations(id) ON DELETE RESTRICT` constraint should be added in a future migration once all driver rows are confirmed to have valid values.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/drivers` | Any | Paginated list |
| GET | `/api/drivers/{id}` | Any | Fetch single driver |
| POST | `/api/drivers` | Admin | Create driver (links `userId`, sets `hubLocationId`) |
| DELETE | `/api/drivers/{id}` | Admin | Delete driver |

---

### 5. Vehicle Management — `vehicle` · `/api/vehicles`

Fleet registration. Capacity is stored in gallons. Vehicles are assigned to shifts at dispatch time; the tracking module keys GPS pings by vehicle ID.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/vehicles` | Any | Paginated list |
| GET | `/api/vehicles/{id}` | Any | Fetch single vehicle |
| POST | `/api/vehicles` | Admin | Register vehicle |
| PUT | `/api/vehicles/{id}` | Admin | Update vehicle details |
| DELETE | `/api/vehicles/{id}` | Admin | Delete vehicle |

---

### 6. Route Definition — `consignment` · `/api/routes`

A route links three fixed points: Source → Hub → Terminal. Distance is stored in km. If `distance_km > 500`, the route is flagged `multiDay = true` and dispatch automatically splits the delivery into two legs (day 1: Source → Hub, day 2: Hub → Terminal).

**Design note — three fixed points:** The fleet operates a hub-and-spoke model. Encoding the three nodes explicitly (not as a flexible waypoint list) keeps queries simple and the availability algorithm straightforward. Trade-off: cannot model routes with more than one relay hub, or direct Source → Terminal trips that bypass the hub.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/routes` | Any | Paginated list |
| GET | `/api/routes/{id}` | Any | Fetch single route |
| POST | `/api/routes` | Admin | Create route (`name`, `sourceId`, `hubId`, `terminalId`) |
| DELETE | `/api/routes/{id}` | Admin | Delete route |

---

### 7. Driver-Location Assignment — `consignment` · `/api/driver-assignments`

Explicitly associates a driver with a source or hub location. These assignments feed the Tier 2 driver pool during dispatch — a driver is eligible for a leg departing from a location if they are assigned there via this table or their `hubLocationId` matches.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/driver-assignments` | Admin | Assign driver to location (`locationId`, `driverId`) |
| GET | `/api/driver-assignments/location/{locationId}` | Any | List all drivers assigned to a location |

---

### 8. Shift Scheduling — `shift` · `/api/shifts`

A shift is a driver's working slot on a specific date with a start/end time window. A `SCHEDULED` shift on the requested date is required for a driver to be considered available for dispatch.

**Design note — vehicle allocated separately:** `shifts.vehicle_id` is nullable. Shift scheduling happens in advance (bulk monthly population), but vehicle assignment happens closer to the departure day based on maintenance and availability. Coupling the two would make bulk creation impossible. The `start()` method enforces that a vehicle is assigned before a shift can go `ACTIVE`. Unique constraints prevent double-booking a vehicle on the same date (`uq_shifts_vehicle_date`) and prevent a driver from being scheduled twice in one day (`uq_driver_shift_date`).

**Design note — weekly time rotation:** `POST /api/shifts/populate` bulk-creates shifts for a driver across a full calendar month. Off days (2 per week, configurable) receive no Shift record — a missing shift is the authoritative signal that the day is off, no `ShiftStatus.OFF` field needed. By default the shift window advances +2 hours per week (week 1 = base, week 2 = base+2h, week 3 = base+4h, week 4 = base+6h) so a single driver covers multiple time bands across the month, improving fleet time coverage. Formula: `offsetHours = ((dayOfMonth - 1) / 7) * 2`. Pass `constantShift=true` to disable rotation.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/shifts` | Any | Paginated list |
| GET | `/api/shifts/{id}` | Any | Fetch single shift |
| GET | `/api/shifts/date?date=` | Any | All non-cancelled shifts on a calendar date |
| GET | `/api/shifts/driver/{driverId}` | Any | All shifts for a driver; optionally filter by `date` or `year`+`month` |
| POST | `/api/shifts` | Admin | Create a single shift for a driver |
| POST | `/api/shifts/populate` | Admin | Bulk-generate a full month of shifts for a driver |
| POST | `/api/shifts/{id}/start` | Driver/Admin | Start shift (vehicle must be assigned) |
| POST | `/api/shifts/{id}/complete` | Driver/Admin | Complete shift |
| POST | `/api/shifts/{id}/cancel` | Driver/Admin | Cancel shift |
| DELETE | `/api/shifts/{id}` | Admin | Delete shift |

---

### 9. Product Catalog — `product` · `/api/products`

Defines what is being transported (fuel grades, material types). Inventory and order items are keyed to a product. Products are created on first use via `findOrCreateByName`.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/products` | Any | Paginated list |
| GET | `/api/products/{id}` | Any | Fetch single product |
| POST | `/api/products` | Admin | Create product |
| DELETE | `/api/products/{id}` | Admin | Delete product |

---

### 10. Inventory Management — `inventory` · `/api/inventory`

Tracks physical stock at every location. One row per `(location, product)` pair holds the current balance. Every stock mutation also appends an `inventory_transaction` row — an append-only audit ledger that answers "what happened and when?" without scanning all mutations.

**Design note — consume at dispatch, not at loading:** `InventoryService.consume` is called during dispatch when an allocation is created, not when the driver physically loads the vehicle. On order failure, all PENDING or LOADED allocations are returned and inventory is restocked. The ledger and balance are updated in the same `@Transactional` block, so they are always consistent (two writes per movement, always atomic).

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/inventory` | Any | Paginated list |
| GET | `/api/inventory/{id}` | Any | Fetch single inventory entry |
| GET | `/api/inventory/location/{locationId}` | Any | All stock at a location |
| GET | `/api/inventory/summary` | Any | Cross-location stock summary grouped by location |
| GET | `/api/inventory/{id}/transactions?date=` | Any | Audit ledger for an inventory entry |
| POST | `/api/inventory` | Admin | Create a single inventory entry |
| POST | `/api/inventory/batch` | Admin | Create or restock multiple products at one location in one call |
| POST | `/api/inventory/{id}/restock` | Admin | Add stock manually |
| POST | `/api/inventory/{id}/consume` | Admin | Deduct stock manually (automated path goes through allocations) |
| DELETE | `/api/inventory/{id}` | Admin | Delete inventory entry |

---

### 11. Order Lifecycle — `order` + `consignment` · `/api/orders`

The core delivery loop. An order moves through: `PENDING` → `DISPATCHED` → `IN_PROGRESS` → `COMPLETED` (or `FAILED`).

**What happens at dispatch (internal, triggered immediately on order creation):**
1. Route is resolved into 1 or 2 legs based on `multiDay`.
2. For each leg, `AvailableDriverService` runs two-tier driver selection:
   - **Tier 1 (preferred):** Drivers whose `hubLocationId` = leg destination, whose last completed trip ended at the leg source, and who have no trip today. Minimises deadhead kilometres — driver is already on-site and heading home.
   - **Tier 2 (fallback):** Drivers with a `SCHEDULED` shift overlapping the time window, assigned to the source location (via `driver_assignments` or `hubLocationId = source`), with no trip today. A driver on an `ACTIVE` shift is excluded even if the window overlaps.
3. `DispatchService` greedily assigns vehicles (greedy bin-packing: fill first available vehicle to capacity, repeat until quantity satisfied).
4. A `Trip` is created per leg and an `Allocation` per ordered product. `InventoryService.consume` reserves stock.
5. Order is marked `DISPATCHED` with the primary shift linked.

**Phase 1 trade-off — synchronous dispatch:** `POST /api/orders` creates the order and immediately dispatches it in the same HTTP request. Phase 2 should publish the order ID to a queue (Kafka or SQS), return `202 Accepted`, and dispatch asynchronously.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/orders` | Any | Paginated list; pass `date` param for a flat list on a specific date |
| GET | `/api/orders/{id}` | Any | Fetch single order |
| GET | `/api/orders/pending` | Any | All PENDING orders awaiting dispatch |
| GET | `/api/orders/driver/{driverId}` | Any | All orders assigned to a driver |
| POST | `/api/orders` | Admin | Create order and dispatch immediately. Body: `sourceLocationId`, `destinationLocationId`, `requestedDate`, `startTime`, `endTime`, `items[]`. |
| POST | `/api/orders/{id}/dispatch` | Admin | Re-dispatch an existing PENDING order (manual retry). |
| POST | `/api/orders/{id}/load` | Driver/Admin | Driver confirms goods physically loaded. Marks all shift allocations as LOADED. |
| POST | `/api/orders/{id}/start` | Driver/Admin | Driver departs — order moves to IN_PROGRESS. |
| POST | `/api/orders/{id}/complete` | Driver/Admin | Delivery confirmed — order moves to COMPLETED. |
| POST | `/api/orders/{id}/fail` | Driver/Admin | Delivery failed. Body: `{ "reason": "..." }`. All allocations returned, inventory restocked. |
| DELETE | `/api/orders/{id}` | Admin | Delete order |

---

### 12. Fleet / Driver Status — `consignment` · `/api/fleet`

Returns the current location of every driver with a non-cancelled shift on the given date. Resolves position in priority order per driver using pre-fetched batch queries (no N+1 per driver).

| `source` value | Meaning |
|----------------|---------|
| `GPS` | Active trip with live vehicle coordinates from the Redis tracking buffer |
| `IN_TRANSIT` | Active trip but no tracking signal — shows the departure location |
| `DELIVERED` | Trip completed today — shows the arrival location |
| `LAST_TRIP` | No trip today — shows the destination of the last completed trip |
| `HUB` | No trip history — shows the driver's assigned hub location |
| `UNKNOWN` | No position can be determined |

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/fleet/status?date=&driverId=` | Any | Full fleet status for a date. Omit `driverId` for all drivers. `date` defaults to today. |

---

## Part 2 — Additional / Enhancement Features

These modules layer on top. The core delivery flow degrades gracefully without them.

---

### A. Location Tracking — `tracking` · `/api/tracking`

Driver devices post location pings which are buffered in Redis (no DB writes per ping). `TrackingFlushJob`, a Quartz cron, flushes the buffer to `gps_locations` every 5 minutes. Fleet status and order location queries read from Redis — no DB hit on the hot path.

**Design note:** Up to 5 minutes of history can be lost in a Redis failure. Acceptable for fleet ops — latest known position matters more than per-second history. Without this module, fleet and order location degrade gracefully to `IN_TRANSIT` / `DELIVERED` / `LAST_TRIP` fallbacks.

**Redis key layout:**
- `tracking:current:{vehicleId}` — latest ping, TTL 20 min (powers fleet status)
- `tracking:buffer:{vehicleId}` — ordered list since last flush, TTL 1 h (consumed by cron job)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/tracking/location` | Any | Buffer a ping. Body: `{ vehicleId, shiftId, latitude, longitude, recordedAt }`. Returns 202. Silently no-op if shift is not ACTIVE. |

---

### B. Order Location Tracking — `consignment` · `/api/orders/{id}/location`

Narrows the fleet-status resolution logic to a single order's active trip. Useful for a customer-facing "where is my delivery?" query.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/orders/{id}/location` | Any | Current position of an order. Response: `{ source, latitude, longitude, vehiclePlate, locationName, recordedAt }` |

---

### C. Route Planning Aids — `consignment` · `/api/routes`

Pre-dispatch visibility tools for dashboards and manual planning. The dispatch engine uses the same logic internally, so these endpoints expose exactly what the system already computes.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/routes/{id}/drivers?shiftDate=&startTime=&endTime=` | Any | Available drivers per leg for a known route on a given date/window |
| GET | `/api/routes/drivers/available?sourceLocationId=&destinationLocationId=&shiftDate=&startTime=&endTime=` | Any | Driver availability for any arbitrary source → destination leg |
| GET | `/api/routes/{id}/vehicles/available?leg=&date=&startTime=&endTime=` | Any | Available vehicles per route leg (`leg=1` = source, `leg=2` = hub) |
| GET | `/api/routes/vehicles/available?sourceLocationId=&date=&startTime=&endTime=` | Any | Available vehicles at any location on a given date/window |

---

### D. Allocation Management — `allocation` · `/api/allocations`

Allocations are created and retired automatically by dispatch and order completion. The API gives admins direct visibility and a single-item override surface, separate from the bulk operations triggered by order events.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/allocations` | Any | Paginated list |
| GET | `/api/allocations/{id}` | Any | Fetch single allocation |
| GET | `/api/allocations/shift/{shiftId}` | Any | All allocations for a shift |
| POST | `/api/allocations` | Admin | Create allocation manually |
| POST | `/api/allocations/{id}/load` | Any | Mark single allocation as LOADED |
| POST | `/api/allocations/{id}/return` | Any | Return single allocation to inventory |
| DELETE | `/api/allocations/{id}` | Admin | Delete allocation |

---

### E. Driver Schedule View

Returns all shifts for a driver with their orders attached per shift — a combined calendar useful for driver-facing apps or reporting.

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/orders/driver/{driverId}/schedule` | Any | List of `{ shift, orders[] }` sorted by shift date |

