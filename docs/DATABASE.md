# Database Schema — Delivery Management System

## Overview

PostgreSQL database with 15 tables grouped into five functional areas:

| Group | Tables |
|-------|--------|
| Identity | `users`, `drivers` |
| Fleet | `vehicles`, `shifts` |
| Reference | `locations`, `products` |
| Inventory | `inventory`, `inventory_transaction`, `allocations` |
| Orders | `orders`, `order_items` |
| Consignment | `routes`, `driver_assignments`, `trips` |
| Tracking | `gps_locations` |

---

## Entity-Relationship Diagram
 
```mermaid
    USERS {
        bigint      id             PK
        varchar     email          UK
        varchar     password_hash
        varchar     role           "ADMIN | DRIVER"
        timestamptz created_at
        timestamptz updated_at
    }

    DRIVERS {
        bigint  id               PK
        varchar name
        varchar license_number   UK
        varchar phone
        varchar status           "ACTIVE | INACTIVE"
        bigint  user_id          FK
        bigint  hub_location_id  "soft ref → locations"
        timestamptz created_at
        timestamptz updated_at
    }

    VEHICLES {
        bigint  id           PK
        varchar plate_number UK
        varchar model
        decimal capacity     "gallons"
        varchar status       "AVAILABLE | IN_USE | MAINTENANCE"
        timestamptz created_at
        timestamptz updated_at
    }

    LOCATIONS {
        bigint  id        PK
        varchar name      UK
        varchar address
        varchar type      "HUB | TERMINAL | SOURCE"
        decimal latitude
        decimal longitude
        timestamptz created_at
        timestamptz updated_at
    }

    PRODUCTS {
        bigint  id          PK
        varchar name        UK
        varchar description
        timestamptz created_at
        timestamptz updated_at
    }

    SHIFTS {
        bigint  id         PK
        bigint  driver_id  FK
        bigint  vehicle_id FK "nullable"
        date    shift_date
        time    start_time
        time    end_time
        varchar status     "SCHEDULED | ACTIVE | COMPLETED | CANCELLED"
        timestamptz created_at
        timestamptz updated_at
    }

    INVENTORY {
        bigint  id               PK
        bigint  location_id      FK
        bigint  product_id       FK
        decimal quantity_gallons "not null, default 0"
        timestamptz created_at
        timestamptz updated_at
    }

    INVENTORY_TRANSACTION {
        bigint  id           PK
        bigint  inventory_id FK
        varchar type         "CONSUME | RESTOCK"
        numeric quantity
        date    tx_date
        varchar note
        timestamptz created_at
        timestamptz updated_at
    }

    ALLOCATIONS {
        bigint  id                 PK
        bigint  shift_id           FK
        bigint  inventory_id       FK
        decimal allocated_quantity
        varchar status             "PENDING | LOADED | RETURNED"
        timestamptz created_at
        timestamptz updated_at
    }

    ORDERS {
        bigint  id             PK
        bigint  shift_id       FK
        bigint  location_id    FK "destination"
        varchar status         "PENDING | IN_PROGRESS | COMPLETED | FAILED"
        varchar failure_reason "nullable"
        timestamptz created_at
        timestamptz updated_at
    }

    ORDER_ITEMS {
        bigint  id                 PK
        bigint  order_id           FK
        bigint  product_id         FK
        decimal assigned_quantity
        decimal delivered_quantity "nullable, filled on completion"
        timestamptz created_at
        timestamptz updated_at
    }

    GPS_LOCATIONS {
        bigint  id          PK
        bigint  vehicle_id  FK
        bigint  shift_id    FK "nullable"
        decimal latitude    "9,6"
        decimal longitude   "9,6"
        timestamptz recorded_at
        timestamptz created_at
        timestamptz updated_at
    }

    ROUTES {
        bigint  id          PK
        varchar name
        bigint  source_id   FK
        bigint  hub_id      FK
        bigint  terminal_id FK
        decimal distance_km "10,2"
        boolean multi_day   "default false"
        varchar status      "ACTIVE | INACTIVE"
        timestamptz created_at
        timestamptz updated_at
    }

    DRIVER_ASSIGNMENTS {
        bigint id          PK
        bigint location_id FK
        bigint driver_id   FK
        timestamptz created_at
        timestamptz updated_at
    }

    TRIPS {
        bigint  id               PK
        bigint  route_id         FK
        bigint  driver_id        FK
        bigint  from_location_id FK
        bigint  to_location_id   FK
        date    trip_date
        varchar status           "PLANNED | IN_PROGRESS | COMPLETED | CANCELLED"
        bigint  shift_id         FK "nullable"
        timestamptz created_at
        timestamptz updated_at
    }

    USERS           ||--||  DRIVERS             : "one-to-one"
    SHIFTS          }|--||  DRIVERS             : "driver_id"
    SHIFTS          }o--o|  VEHICLES            : "vehicle_id (nullable)"
    INVENTORY       }|--||  LOCATIONS           : "location_id"
    INVENTORY       }|--||  PRODUCTS            : "product_id"
    INVENTORY_TRANSACTION }|--|| INVENTORY      : "inventory_id"
    ALLOCATIONS     }|--||  SHIFTS              : "shift_id"
    ALLOCATIONS     }|--||  INVENTORY           : "inventory_id"
    ORDERS          }|--||  SHIFTS              : "shift_id"
    ORDERS          }|--||  LOCATIONS           : "destination location_id"
    ORDER_ITEMS     }|--||  ORDERS              : "order_id"
    ORDER_ITEMS     }|--||  PRODUCTS            : "product_id"
    GPS_LOCATIONS   }|--||  VEHICLES            : "vehicle_id"
    GPS_LOCATIONS   }o--o|  SHIFTS              : "shift_id (nullable)"
    ROUTES          }|--||  LOCATIONS           : "source/hub/terminal (3 FKs)"
    DRIVER_ASSIGNMENTS }|--|| LOCATIONS         : "location_id"
    DRIVER_ASSIGNMENTS }|--|| DRIVERS           : "driver_id"
    TRIPS           }|--||  ROUTES              : "route_id"
    TRIPS           }|--||  DRIVERS             : "driver_id"
    TRIPS           }|--||  LOCATIONS           : "from/to location (2 FKs)"
    TRIPS           }o--o|  SHIFTS              : "shift_id (nullable)"
```

> **Note — multiple FKs to `locations`:**
> `routes` has three separate FKs: `source_id`, `hub_id`, `terminal_id`.
> `trips` has two: `from_location_id`, `to_location_id`.
> Both are shown collapsed as single lines above for readability.

---

## Tables

### `users`
System accounts. Every driver must have a corresponding user row.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| email | varchar(255) | unique, not null |
| password_hash | varchar(255) | bcrypt hash, not null |
| role | varchar(20) | `ADMIN` or `DRIVER` |
| created_at / updated_at | timestamptz | auto-managed |

---

### `drivers`
Driver profile, linked 1-to-1 with a user account.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| name | varchar(255) | not null |
| license_number | varchar(100) | unique, not null |
| phone | varchar(20) | |
| status | varchar(20) | `ACTIVE` / `INACTIVE` |
| user_id | bigint | FK → users |
| hub_location_id | bigint | soft reference to `locations.id` (no FK constraint — see design decisions) |

---

### `vehicles`
Tanker fleet. Capacity is stored in gallons.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| plate_number | varchar(50) | unique, not null |
| model | varchar(255) | |
| capacity | decimal(12,2) | gallons |
| status | varchar(20) | `AVAILABLE` / `IN_USE` / `MAINTENANCE` |

---

### `locations`
Hubs, terminals, and source depots. Used everywhere as source and destination.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| name | varchar(255) | unique, not null |
| address | varchar(500) | |
| type | varchar(20) | `HUB` / `TERMINAL` / `SOURCE` |
| latitude | decimal(9,6) | added in V4 |
| longitude | decimal(9,6) | added in V4 |

---

### `products`
Fuel product catalogue (Diesel, Petrol, etc.).

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| name | varchar(100) | unique, not null |
| description | varchar(500) | |

---

### `shifts`
One shift = one driver on one date, optionally assigned a vehicle.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| driver_id | bigint | FK → drivers, not null |
| vehicle_id | bigint | FK → vehicles, **nullable** — allocated separately |
| shift_date | date | not null |
| start_time | time | not null, default 08:00 |
| end_time | time | not null, default 16:00 |
| status | varchar(20) | `SCHEDULED` / `ACTIVE` / `COMPLETED` / `CANCELLED` |

**Unique constraints:**
- `uq_shifts_vehicle_date (vehicle_id, shift_date)` — one vehicle per day
- `uq_driver_shift_date (driver_id, shift_date)` — one shift per driver per day

---

### `inventory`
Current stock level at a location for a product. One row per (location, product) pair.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| location_id | bigint | FK → locations |
| product_id | bigint | FK → products |
| quantity_gallons | decimal(14,2) | current balance, default 0 |

**Unique constraint:** `uq_inventory_location_product (location_id, product_id)`

---

### `inventory_transaction`
Append-only audit ledger for every stock movement. Never updated, only inserted.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| inventory_id | bigint | FK → inventory |
| type | varchar(20) | `CONSUME` / `RESTOCK` |
| quantity | numeric(12,3) | always positive; direction derived from `type` |
| tx_date | date | business date of the movement |
| note | varchar(255) | free-text reason (e.g. "Order #42 delivery completed") |

---

### `allocations`
Fuel loaded onto a specific shift's vehicle from an inventory location.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| shift_id | bigint | FK → shifts |
| inventory_id | bigint | FK → inventory (source location + product) |
| allocated_quantity | decimal(14,2) | |
| status | varchar(20) | `PENDING` → `LOADED` → `RETURNED` |

---

### `orders`
A delivery order assigned to a shift, destined for a location.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| shift_id | bigint | FK → shifts (carries driver + vehicle) |
| location_id | bigint | FK → locations (delivery destination) |
| status | varchar(20) | `PENDING` / `IN_PROGRESS` / `COMPLETED` / `FAILED` |
| failure_reason | varchar(500) | set on FAILED status |

---

### `order_items`
One row per product in an order. Delivered quantity is recorded when the order completes.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| order_id | bigint | FK → orders |
| product_id | bigint | FK → products |
| assigned_quantity | decimal(14,2) | what was loaded |
| delivered_quantity | decimal(14,2) | **nullable** — filled by driver on completion |

---

### `gps_locations`
Raw location pings from vehicles. Written by `TrackingFlushJob`, a Quartz job that flushes the Redis buffer every 5 minutes.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| vehicle_id | bigint | FK → vehicles |
| shift_id | bigint | FK → shifts, **nullable** |
| latitude | decimal(9,6) | |
| longitude | decimal(9,6) | |
| recorded_at | timestamptz | device timestamp of the ping |

**Key index:** `idx_gps_vehicle_time (vehicle_id, recorded_at DESC)` — powers "latest position per vehicle" queries without a subquery scan.

---

### `routes`
Three-point fuel delivery path: Source → Hub → Terminal.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| name | varchar(255) | |
| source_id | bigint | FK → locations |
| hub_id | bigint | FK → locations |
| terminal_id | bigint | FK → locations |
| distance_km | decimal(10,2) | straight-line Source → Terminal |
| multi_day | boolean | true when distance > 500 km |
| status | varchar(20) | `ACTIVE` / `INACTIVE` |

---

### `driver_assignments`
Assigns drivers to serve a particular location (source depot or hub). Used by the availability algorithm to find who is based at a given hub.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| location_id | bigint | FK → locations |
| driver_id | bigint | FK → drivers |

**Unique constraint:** `uq_driver_assignment (location_id, driver_id)`

---

### `trips`
One executed route leg on a specific date by a single driver. A multi-day route produces two trip rows.

| Column | Type | Notes |
|--------|------|-------|
| id | bigserial | PK |
| route_id | bigint | FK → routes |
| driver_id | bigint | FK → drivers |
| from_location_id | bigint | FK → locations |
| to_location_id | bigint | FK → locations |
| trip_date | date | |
| status | varchar(20) | `PLANNED` / `IN_PROGRESS` / `COMPLETED` / `CANCELLED` |
| shift_id | bigint | FK → shifts, **nullable** — linked after shift is created |

---

## Constraints & Indexes Summary

| Table | Constraint / Index | Columns | Purpose |
|-------|--------------------|---------|---------|
| users | UK | email | unique login |
| drivers | UK | license_number | unique license |
| vehicles | UK | plate_number | unique fleet identifier |
| locations | UK | name | unique location name |
| products | UK | name | unique product name |
| shifts | UK `uq_shifts_vehicle_date` | vehicle_id, shift_date | one vehicle per day |
| shifts | UK `uq_driver_shift_date` | driver_id, shift_date | one shift per driver per day |
| inventory | UK `uq_inventory_location_product` | location_id, product_id | single stock row per slot |
| driver_assignments | UK `uq_driver_assignment` | location_id, driver_id | no duplicate assignments |
| gps_locations | IDX `idx_gps_vehicle_time` | vehicle_id, recorded_at DESC | fast "latest ping" lookup |
| inventory_transaction | IDX `idx_inv_tx_date` | tx_date | date-range ledger queries |

---

## Schema Evolution

| Migration | Change |
|-----------|--------|
| V1 | Initial schema: drivers, vehicles, orders, order_items (v1 shape) |
| V2 | Extract `users` table; drivers lose `email`, gain `user_id` FK |
| V3 | Add locations, products, shifts, inventory, allocations, gps_locations; migrate orders to use shift + location FKs instead of free-text fields |
| V4 | Add GPS coordinates to locations; add `start_time`/`end_time` to shifts; make `vehicle_id` nullable on shifts; add routes and driver_assignments |
| V5 | Seed mock data |
| V6 | Add `inventory_transaction` audit ledger |
| V7 | Add `uq_driver_shift_date` unique constraint |
| V8 | Add `hub_location_id` column to drivers |
