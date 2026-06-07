# Delivery Management — FuelPanda

REST API for fuel logistics: fleet dispatch, driver scheduling, route planning, and real-time vehicle tracking.

## Tech Stack

- **Java 17** · Spring Boot · Multi-module Gradle
- **PostgreSQL** — primary store (Flyway migrations)
- **Redis** — GPS/tracking buffer + user role cache
- **Quartz** — periodic flush of tracking pings to DB

---

## Local Setup

### Prerequisites

- Java 17+
- Docker

### Step 1 — Start infrastructure

```bash
docker compose up -d
```

Starts PostgreSQL on **port 5433** and Redis on **port 6379**.

### Step 2 — Start the app

```bash
./gradlew :app:bootRun
```

Flyway runs automatically on startup and applies all schema migrations (V1–V9). The app is available at **http://localhost:8080**.

### Step 3 — Seed mock data

```bash
./gradlew :app:seedDb
```

Loads `db/seed/mock_data.sql` into the running database and exits. This is a one-time step for local development — the app does not need to be restarted after seeding.

> **Note:** The app must be running (Step 2) before seeding, since the seed runner connects via the same datasource.

After seeding, the database contains:

| Entity | Count | Details |
|--------|-------|---------|
| Locations | 9 | 6 terminals (Mumbai, Nagpur, Pune, Delhi, Hyderabad, Jaipur) + 3 hubs (Nashik, Bhopal, Ahmedabad) |
| Products | 3 | Diesel, Petrol, LPG |
| Vehicles | 30 | Distributed across all source locations; each has a completed seed trip so dispatch can find them |
| Drivers | 20 | 1 admin + 19 drivers with hub assignments, driver assignments, and shifts through July 2026 |
| Routes | 10 | Covers Mumbai, Nagpur, Hyderabad, Pune, Delhi origins — single-day and multi-day |
| Inventory | Full | All location × product combinations stocked |

### Step 4 — You're ready to place orders

Sign in to get your user ID, then place an order. See [Placing Your First Order](#placing-your-first-order) below.

---

## Authentication

All API requests require an `X-User-Id` header. Get it by signing in:

```http
POST /signin
Content-Type: application/json

{
  "email": "rajesh.kumar@gmail.com",
  "password": "password"
}
```

Response includes `userId` and `role`. Use `userId` as the header value in subsequent requests:

```
X-User-Id: 1
```

**Seeded accounts (all passwords: `password`):**

| Email | Role |
|-------|------|
| `rajesh.kumar@gmail.com` | ADMIN |
| `arjun.sharma@gmail.com` | DRIVER |
| `venkat.reddy@gmail.com` | DRIVER |
| `rajan.kapoor@gmail.com` | DRIVER |

---

## Placing Your First Order

The dispatch engine finds a matching route, selects available vehicles at the source, assigns drivers, and creates trips — all in one call.

```http
POST /api/orders
X-User-Id: 1
Content-Type: application/json

{
  "sourceName": "Mumbai Terminal",
  "destinationName": "Nashik Hub",
  "requestedDate": "2026-07-01",
  "requestedStartTime": "07:00",
  "requestedEndTime": "17:00",
  "items": [
    { "productId": 1, "assignedQuantity": 25000 }
  ]
}
```

The response returns the full dispatch result: route, legs, assigned vehicles, drivers, and trip IDs.

**Available routes after seeding:**

| Source | Destination | Type |
|--------|-------------|------|
| Mumbai Terminal | Nashik Hub | Single-day |
| Mumbai Terminal | Nagpur Terminal | Multi-day (via Nashik) |
| Mumbai Terminal | Pune Terminal | Single-day |
| Mumbai Terminal | Ahmedabad Hub | Single-day |
| Mumbai Terminal | Delhi Terminal | Multi-day (via Ahmedabad) |
| Nagpur Terminal | Delhi Terminal | Multi-day (via Bhopal) |
| Hyderabad Terminal | Nagpur Terminal | Single-day |
| Hyderabad Terminal | Delhi Terminal | Multi-day (via Nagpur) |
| Pune Terminal | Hyderabad Terminal | Single-day |
| Delhi Terminal | Jaipur Terminal | Single-day |

**Product IDs** (use in order items):
- `1` — Diesel
- `2` — Petrol
- `3` — LPG

---

## API Reference

Full OpenAPI spec: **http://localhost:8080/swagger-ui.html**

Postman collection: `docs/delivery-management.postman_collection.json`

### Core endpoints

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/signin` | — | Sign in, returns userId + role |
| POST | `/api/orders` | Any | Create order and trigger dispatch |
| GET | `/api/orders` | Any | List all orders |
| GET | `/api/orders/pending` | Any | List undispatched orders |
| GET | `/api/orders/{id}` | Any | Get order details |
| GET | `/api/routes` | Any | List all routes |
| GET | `/api/routes/{id}/drivers` | Any | Available drivers for a route + date |
| GET | `/api/routes/{id}/vehicles/available` | Any | Available vehicles for a route leg |
| GET | `/api/fleet/status` | Any | Live vehicle positions (from Redis) |
| POST | `/api/tracking/location` | Driver | Post a GPS ping |
| GET | `/api/drivers` | Any | List drivers |
| GET | `/api/vehicles` | Any | List vehicles |
| GET | `/api/shifts` | Any | List shifts |
| POST | `/api/admin/users` | Admin | Create user |
| POST | `/api/drivers` | Admin | Register driver |
| POST | `/api/vehicles` | Admin | Register vehicle |

---

## Database Management

```bash
# Apply pending migrations only (no app start)
./gradlew :app:flywayMigrate

# Drop all tables and re-run all migrations from scratch
./gradlew :app:flywayClean :app:flywayMigrate

# Load mock data (run after migrations are applied)
./gradlew :app:seedDb
```

> `flywayClean` + `flywayMigrate` + `seedDb` gives a fully fresh local database.

---

## Module Structure

```
common       – shared base classes, filters, API response, exceptions
location     – Location entity (terminal / hub)
product      – Product catalog
user         – User entity + Redis cache
driver       – Driver entity + Redis cache
vehicle      – Vehicle entity
shift        – Shift scheduling (driver + date/time)
inventory    – Stock per location/product
allocation   – Inventory allocation to a trip
order        – Delivery order (pre-dispatch through completion)
tracking     – GPS ping buffer (Redis) + Quartz flush job
auth         – Sign-in/sign-out, role check filter
consignment  – Route, DriverAssignment, Trip, dispatch engine
app          – Boot entry point, Flyway migrations, seed runner
```
