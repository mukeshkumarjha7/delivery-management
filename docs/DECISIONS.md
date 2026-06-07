# Technical Decisions & Trade-offs

## 1. Architecture: Multi-Module Gradle

**Decision:** 
Split the system into multiple modules 
`common`, `user`, `driver`, `vehicle`, `location`, `product`, `shift`, `inventory`, `allocation`, `order`, `tracking`, `auth`, `consignment`, `app`

Each domain owns its entities, persistence layer, service, and controller. 
Module boundaries prevent accidental cross-cutting — you cannot call `AllocationRepository` from `OrderService` unless the build explicitly declares the dependency. 
This caught several coupling issues early (e.g. `order` should not know about `allocation` internals).

**Trade-off:** 
Gradle multi-project builds are slower to configure and harder to set up than a single-module app. 
The overhead is justified here because the domain boundaries are stable and the fleet domain genuinely has independent sub-domains.

**Rule enforced:** 
Cross-module data access always goes through the owning module's `Service`, never its `Persistence` or `Repository`. 
This preserves transaction boundaries and caching inside the owning module.

---

## 2. Authentication: Header-Based, No Tokens

**Decision:** 
JWT or session tokens will be implemented in future. 
After sign-in, clients pass `X-User-Id: <id>` on every request. Two Spring filters run in order:

1. `AuthFilter` (common) — validates header is present and numeric; stores `userId` in request attribute.
2. `RoleCheckFilter` (auth) — loads `UserCacheDto` from Redis; stores role; blocks `/api/admin/**` paths for non-admins.

**Why:** The system is an internal operations platform, not a public API. Simplifying auth removes token expiry edge cases, refresh-token logic, and key-rotation complexity. The Redis user cache means role resolution is sub-millisecond with no DB hit on the hot path.

**Trade-off:** 
Currently app is insecure for a public internet endpoint — any caller who knows a valid user ID can impersonate them. 
Acceptable for an initial app implementation. A JWT layer can be added to `auth` module in future without touching any other module.

**Redis user cache TTL:** 30 minutes. Stale role after a role change resolves itself within 30 minutes; no explicit cache invalidation is implemented yet.

---

## 3. Domain Assumptions (Business Rules)

**Fuel delivery model:**
Fuel is delivered from a fixed source terminal to a fixed destination hub or terminal. Deliveries are long-haul; orders span a single route defined by three points: source → hub → terminal.

**Distance threshold for multi-day delivery:**
If the total route distance exceeds 500 km, the delivery is classified as multi-day (`route.multi_day = true`). Maximum span is 2 days. Leg 1 (day 1): source terminal → hub. Leg 2 (day 2): hub → destination terminal. Destination can be a hub or terminal.

**Driver hub assignment and return constraint:**
Each driver is assigned to a home hub (`driver.hub_location_id`). After completing a delivery, a driver must return to their home hub within 3 days. This bounds the transit-driver pool size and prevents drivers from drifting to distant hubs indefinitely.

**Driver shifts and weekly time rotation:**
- Each driver works an 8-hour shift per day with 2 days off per week.
- Shifts are bulk-populated at the start of each month via `POST /api/shifts/populate`.
- The working days (weekdays) remain the same across the whole month, but the shift time window advances by +2 hours per week (week 1 = base, week 2 = base+2h, etc.) so that a single driver covers multiple time bands in a month. An optional `constantShift=true` overrides this.
- This rotation means the fleet covers more hours of the day across drivers without requiring split shifts.

**Order lifecycle and dispatch coupling:**
After an order is created (PENDING), the dispatch service is called immediately within the same HTTP request to allocate a driver and vehicle. This is a Phase 1 implementation. Phase 2 replaces the inline call with a queue-based mechanism (e.g. Kafka or SQS) so that `POST /api/orders` returns immediately and dispatch happens asynchronously.

**Inventory consumed at dispatch, not at loading:**
Source inventory is consumed (reserved) when dispatch succeeds, not when the driver physically loads the tanker. When the driver confirms loading (`POST /api/orders/{id}/load`), the allocation status moves to LOADED — a tracking state only, with no additional inventory change. On order failure, all PENDING or LOADED allocations are returned (inventory restocked).

---

## 4. Shift Design: Vehicle Allocated Separately

**Decision:** `shifts.vehicle_id` is nullable. A shift is created first (driver + date + time window) and a vehicle is allocated in a separate API call.

**Why:** In practice, shift scheduling happens in advance (bulk monthly population), but vehicle assignment happens closer to the departure day based on which tankers are available and have passed maintenance checks. Coupling these two operations would make bulk shift creation impossible until every vehicle is confirmed.

**Trade-off:** The business logic for "can this shift start?" must check that a vehicle is assigned (`shift.getVehicle() != null`). The `start()` method on the service enforces this guard.

**Unique constraints added:**
- `uq_shifts_vehicle_date` — prevents double-booking a vehicle on the same date.
- `uq_driver_shift_date` (added in V7) — prevents a driver being scheduled twice on the same day. Added later because the V3 design only protected vehicles, overlooking driver double-booking.

---

## 5. Shift Time Rotation (Monthly Population)

**Decision:**
A driver is associated to a hub or terminal. Each driver will have 2 days off per week.
We will populate driver shift for whole month. During working days population working days will remina same every week for whole month
but by default driver will have different working shift every week so that a driver can cover multiple time slot in a month.
It will increase our time coverage. If needed we can set same shift every day for a given driver when creating shift for a month.

`POST /api/shifts/populate` bulk-creates shifts for a driver across an entire month. 
By default, the shift window advances by +2 hours per week (week 1 = base, week 2 = base+2h, week 3 = base+4h, week 4 = base+6h). 
An optional `constantShift=true` flag overrides this.

**Why:** With a rotating schedule, drivers on different weeks cover different time bands throughout the day. When an order needs delivery at 2pm–7pm, the system has candidates from multiple drivers rather than all drivers being on the 8am–4pm band simultaneously. The rotation is computed at write time (per-shift start/end stored in DB) so queries stay simple.

**Formula:** `weekIndex = (dayOfMonth - 1) / 7` → `offsetHours = weekIndex * 2`.

**Trade-off:** Rotation is always in 2-hour increments and always forward. Late-night shifts (e.g. base 10pm) would overflow past midnight, which `LocalTime.plusHours()` handles via wrap-around. No guard exists for this edge case; if night shifts are ever used, the formula needs adjustment.

---

## 6. Driver Availability Algorithm

**Decision:** A driver is eligible for a route leg only if they have a **SCHEDULED shift whose time window overlaps** with the order's requested time window on that date. This is checked via `shiftService.hasShiftOnDate()` and `shift.overlapsWith(date, from, to)`.

**Rest days are explicit — no shift = off day.** When `POST /api/shifts/populate` runs at the start of the month, it creates Shift records only for working days. Off days (e.g. Thursday + Friday, configurable per driver) receive no Shift record at all. A missing Shift is the authoritative signal that the day is off — no separate `ShiftStatus.OFF` field is needed.

**Two-tier selection within available drivers:**

1. **Tier 1 — return-home drivers (preferred):** Driver's `hub_location_id` equals the leg's *destination*. They finished a prior leg at the leg's *source* (last completed trip ended there). They have no other trip assigned on this date. This prioritises drivers who are already at the right place and heading home, minimising deadhead kilometres.

2. **Tier 2 — source-assigned drivers (fallback):** Driver is assigned to the source location (via `driver_assignments` table or `hub_location_id = source`). They have a scheduled shift on this date (working day, not off day). They have no trip already assigned on this date. They have a SCHEDULED (not ACTIVE) shift whose window overlaps the order window.

**Why two tiers:** Tier 1 is operationally optimal — the driver is already on-site and heading back to their hub, so assigning this trip adds zero extra movement. Tier 2 is needed when no Tier 1 driver exists (e.g. first trip of the day from a fresh hub).

**`ACTIVE` vs `SCHEDULED` shift check:** A shift goes `ACTIVE` when the driver starts it. The availability filter uses `shift.getStatus() == ShiftStatus.SCHEDULED` — a driver already on a trip (ACTIVE shift) is excluded even if the time windows overlap.

**Trade-off:** The availability check fetches all of a driver's shifts and filters in application memory (`shiftService.findByDriverId(driverId).stream().filter(...)`). This is an N+1 pattern — for a hub with many drivers it issues one query per driver. Acceptable at current fleet scale; a dedicated repository method filtering by `driverId + date + status` would be more efficient at scale.

---

## 7. Inventory Ledger Pattern

**Decision:** `inventory.quantity_gallons` is the current balance (mutable). Every mutation (consume / restock) also inserts a row into `inventory_transaction` (append-only audit log).

**Why:** The `inventory` table answers "how much is here now?" with a single row lookup. The `inventory_transaction` table answers "what happened and when?" without scanning all mutations. This is the standard double-entry-inspired pattern for stock systems.

**Trade-off:** Two writes per stock movement (update `inventory` + insert `inventory_transaction`). Both happen in the same `@Transactional` block, so they are atomic. The risk of drift (balance ≠ sum of transactions) exists if old rows are manually patched; there is no periodic reconciliation job yet.

---

## 8. Route Design: Three Fixed Points

**Decision:** A route is always Source → Hub → Terminal. Distance is stored in km. `multi_day = true` when `distance_km > 500` — the journey splits over two days with the hub as the overnight stop.

**Why:** The fleet operates a hub-and-spoke model. The terminal is the final delivery point; the hub is the relay. Encoding the three points explicitly (not as a flexible list of waypoints) keeps queries simple and the availability algorithm straightforward.

**Trade-off:** Cannot model routes with more than one relay hub, or direct Source → Terminal routes that bypass a hub. For the current fleet topology this is sufficient.

---

## 9. Tracking: Redis Buffer + Quartz Flush

**Decision:** Location pings from vehicles are buffered in Redis (not written to DB immediately). A Quartz job (`TrackingFlushJob`) flushes the buffer to `gps_locations` every 5 minutes. Fleet status (`GET /api/fleet/status`) and order location (`GET /api/orders/{id}/location`) read from Redis — no DB hit.

**Why:** At fleet scale, writing every tracking ping directly to PostgreSQL creates high write pressure. Redis absorbs the write burst; the DB only receives batch inserts every 5 minutes. Fleet status queries are served from Redis for sub-millisecond response.

**Trade-off:** Up to 5 minutes of location history can be lost in a Redis failure. For a fleet operations system, this is acceptable — the latest known position is more important than a complete second-by-second history. If the Quartz job fails, data accumulates in Redis until the next successful run.

---

## 10. Multi-Vehicle Assignment (Greedy Bin-Packing in DispatchService)

**Decision:** `DispatchService.distributeItemAcrossVehicles` is a private greedy method that packs an item's requested quantity across a pool of available vehicles. It lives in `DispatchService` (not `OrderService`) because vehicle assignment only happens at dispatch time.

**Strategy:** 
1. Take the first available vehicle from the source location's pool.
2. Fill it to its capacity (or fully, if capacity ≥ remaining quantity).
3. Repeat until the requested quantity is satisfied.

**Why greedy:** Simple, predictable, and fast. For a fleet of tankers carrying bulk liquid, partial fills are unavoidable (no tanker holds exactly the order quantity). The greedy approach saturates vehicles in arrival order, matching operational practice where the dispatcher picks the most recently arrived tanker first.

**Trade-off:** Does not attempt to optimise for minimum number of vehicles. A bin-packing optimisation could reduce vehicle count but would add significant complexity for marginal benefit.

---

## 11. Entities: No Lombok, No Setters

**Decision:** All JPA entities are written with explicit getters and domain methods. No `@Setter`, no Lombok `@Data` or `@Builder`. Mutations go through named domain methods (`shift.assignVehicle(v)`, `order.start()`, `allocation.markLoaded()`).

**Why:** Setter-driven entities allow callers to put the object into any state from anywhere. Domain methods encode the legal transitions and can enforce invariants (e.g. `start()` only sets `ACTIVE`, it does not accept a `ShiftStatus` parameter). Lombok `@Data` on JPA entities also causes well-known pitfalls with `equals`/`hashCode` on lazy-loaded collections.

---

## 12. All Relations: `FetchType.LAZY`

**Decision:** Every `@ManyToOne` and `@OneToMany` uses `FetchType.LAZY`.

**Why:** Eager loading on JPA relations leads to N+1 query problems and over-fetching. Lazy loading forces the service layer to be explicit about what it needs. This is the recommended default for production JPA applications.

**Trade-off:** Lazy relations accessed outside a transaction throw `LazyInitializationException`. Tests that use real entities (not mocks) and access relations must do so within a transaction or must fetch eagerly via a JPQL join. Current tests use mocks or `ReflectionTestUtils.setField` to avoid this.

---

## 13. DTO Strategy: Static `from()` Factory Methods

**Decision:** DTOs are Java records. Mapping from entity to DTO is done via a static `from(Entity)` factory method on the record.

**Why:** Simple, zero-dependency approach. No annotation processing, no MapStruct setup, no separate mapper class for the current scope. Records are immutable by default and Jackson-compatible since 2.12.

**Trade-off:** As the number of DTOs grows, the mapping logic scattered across records becomes harder to test systematically. MapStruct or a dedicated `XMapper` class is the planned next step.

---

## 14. `drivers.hub_location_id` — Soft Reference, No FK Constraint

**Decision:** `hub_location_id` on `drivers` stores a `locations.id` value but there is no `REFERENCES locations(id)` foreign key constraint in the DDL.

**Why:** V8 added this column in a hurry to unblock the availability algorithm. A proper FK would require all existing driver rows to be back-filled with valid location IDs before the constraint could be applied. The soft reference was a pragmatic choice to ship the feature without a complex data migration.

**Known risk:** A hub location could be deleted while drivers still reference it, silently breaking the availability algorithm. A FK constraint (with `ON DELETE RESTRICT`) should be added in a future migration once driver data is fully populated.

---

## 15. Testing Strategy

**Unit tests only (per module):** Every domain module has a `service/`, `controller/`, and `persistence/` test class. All external dependencies are mocked with Mockito (`@ExtendWith(MockitoExtension.class)` strict mode).

**Strict Mockito:** `UnnecessaryStubbingException` is enabled by default. Shared mock-factory helpers that are used across multiple tests use `lenient().when(...)` only where the stub is legitimately not called in every test.

**No integration tests in domain modules:** Integration tests (real DB via Testcontainers) live only in the `app` module. Domain module tests are fast and have no infrastructure dependency.

**Trade-off:** Mock-based tests do not catch SQL/JPA issues (wrong column names, missing indexes, constraint violations). The `app` module's integration tests cover that layer. Currently the Testcontainers setup in `app` has a missing dependency (`org.testcontainers:junit-jupiter`) — a pre-existing issue unrelated to domain logic.

---

## 16. Application-Level JOINs

**Decision:** The service layer assembles related data through multiple single-table queries rather than SQL JOINs. For example, `OrderService.getDriverSchedule` fetches shifts, then for each shift fetches its orders; `DriverLocationService` fetches shifts, then for each shift queries current trip and GPS position separately.

**Why:** The domain module boundary rule (modules cannot directly access another module's repository) makes DB-level JOINs across module tables impossible without coupling the modules at the persistence layer. Application-level composition respects the module boundary: each module's repository only touches its own table.

**Trade-off:** For small fleet sizes (hundreds of drivers, thousands of orders), the overhead is negligible. At large scale (tens of thousands of active shifts), the N+1 query pattern will surface as a latency issue. Future mitigation options: Redis caching per entity, a dedicated read-model (CQRS read side), or introducing a cross-module analytics module with its own denormalised schema.

---

## 17. User Authentication (Simplified for Phase 1)

**Decision:** After sign-in, the client passes the raw numeric user ID in the `X-User-Id` header. The server trusts this value after validating it is a real user in the Redis cache. No JWT, no session token, no encryption.

**Why:** Internal operations platform; not a public API. Removing token management eliminates expiry/refresh complexity and speeds up early development.

**Known risk:** Any client who knows a valid user ID can impersonate that user. Acceptable for Phase 1. Phase 2 adds an encrypted session token so the server can verify the caller without trusting the raw ID.

---

## Pending / Known Gaps

### Domain / API Gaps

- **Trip HTTP API (`TripService` / `TripController`)**  
  The `Trip` entity and `TripRepository` are fully implemented. Trips are created automatically by `DispatchService` during order dispatch, and queried internally by `DriverLocationService` for fleet status and order location. However, there is no admin-facing CRUD API to list, inspect, or cancel individual trips. A future `TripController` would expose `GET /api/trips`, `GET /api/trips/{id}`, and `POST /api/trips/{id}/cancel`.

- **Batch inventory creation / update**  
  `POST /api/inventory` creates one inventory entry (one product at one location) per request. When setting up a new terminal, an admin must send a separate request for every product stocked there. A `POST /api/inventory/batch` endpoint accepting a list of `{locationId, productId, quantity}` would streamline terminal onboarding considerably.

- **`hub_location_id` foreign key constraint**  
  `drivers.hub_location_id` is stored as a plain integer column with no `REFERENCES locations(id)` constraint. This was intentional when the column was added (to avoid a blocking data migration), but it means a location can be deleted while drivers still reference it, silently breaking the driver availability algorithm. A future migration should add the FK constraint with `ON DELETE RESTRICT` once all driver rows are confirmed to have valid location IDs.

### Phase 2

- **Queue-based dispatch**  
  Currently, `POST /api/orders` creates the order and immediately calls `DispatchService` in the same HTTP request. If dispatch takes long (route planning across many drivers) or fails transiently, the client receives a slow or failed response. Phase 2 should publish the new order ID to a queue (Kafka or SQS) and return `202 Accepted` immediately. A consumer worker picks up the message and runs dispatch asynchronously, notifying the caller via a webhook or status poll.

- **Session token authentication**  
  Clients currently pass the raw numeric user ID (`X-User-Id: 42`) and the server trusts it. Any caller who knows a valid user ID can impersonate that user. Phase 2 should issue an opaque signed token (HMAC or JWT) at sign-in and require it on every subsequent request. The `auth` module is the right place for this — no other module needs to change.

- **Database connection pool tuning**  
  HikariCP is on its default settings (10 connections). At fleet scale — many concurrent driver apps sending GPS pings, admins dispatching orders, and the Quartz flush job all hitting the DB simultaneously — the default pool will saturate. Pool size should be calculated based on expected concurrency (`connections = (core_count * 2) + effective_spindle_count`) and set explicitly in `application.properties`.

- **Database indexes**  
  Most foreign key columns (`driver_id`, `shift_id`, `order_id`, `location_id`, `status`) are queried frequently in `WHERE` and `JOIN` conditions but have no explicit indexes beyond the primary key. As data grows, queries in `DriverLocationService` (find active shift for driver), `AvailableDriverService` (find trips by location and date range), and `TripRepository` (find by orderId) will degrade to full table scans. An index analysis pass and a Flyway migration adding composite indexes should be completed before production load testing.

- **API rate limiting**  
  There is no rate limiting on any endpoint. A driver app that has a bug could flood `POST /api/tracking/location` with thousands of pings per second, exhausting the Redis connection pool. Rate limiting per `X-User-Id` (e.g. via a Spring filter backed by a Redis sliding-window counter, or an API gateway rule) should be added before exposing the service externally.

- **Tracking flush error handling**  
  The Quartz job (`TrackingFlushJob`) that flushes location pings from Redis to PostgreSQL every 5 minutes has no retry logic. If the DB is temporarily unavailable during a flush, all buffered pings for that window are silently lost. A dead-letter mechanism (write failed pings to a fallback Redis key and retry on the next cycle) would improve durability with minimal complexity.

- **Inventory reconciliation job**  
  `inventory.quantity_gallons` is the live balance and `inventory_transaction` is the append-only audit log. If a bug or a manual DB edit causes the balance to drift from the sum of transactions, there is no automated detection. A scheduled reconciliation job that compares `SUM(quantity_delta)` from `inventory_transaction` against the balance and alerts on drift would catch data integrity issues early.

- **`OrderService` cache**  
  `OrderService.findById` hits the database on every call. Orders are read far more often than they are written (drivers polling their current order, dispatch checking status, fleet status resolving order IDs from trips). A Redis cache with a short TTL (e.g. 60 seconds) on `Order` by ID would significantly reduce DB read load on the hot path, following the same pattern as `UserCacheService`.
