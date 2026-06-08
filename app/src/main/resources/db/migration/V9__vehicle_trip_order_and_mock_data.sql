-- =============================================================================
-- V9: Vehicle moved to Trip, order pre-dispatch columns, and mock data
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. Remove vehicle from shifts
--    Shift is now driver-only. Vehicle is tracked on Trip instead.
--    This allows a vehicle to serve multiple drivers across different route legs
--    (assigned per-trip, not per-shift) and enables time-overlap-based availability checks.
-- -----------------------------------------------------------------------------
ALTER TABLE shifts DROP CONSTRAINT IF EXISTS uq_shifts_vehicle_date;
ALTER TABLE shifts DROP COLUMN IF EXISTS vehicle_id;

-- -----------------------------------------------------------------------------
-- 2. Create trips table (vehicle + driver + route leg + time window)
--    Vehicle availability is derived from the most recent trip's toLocation matching
--    the new trip's fromLocation, with no time-window overlap.
-- -----------------------------------------------------------------------------
CREATE TABLE trips (
    id               BIGSERIAL    PRIMARY KEY,
    route_id         BIGINT       NOT NULL REFERENCES routes (id),
    driver_id        BIGINT       NOT NULL REFERENCES drivers (id),
    vehicle_id       BIGINT       REFERENCES vehicles (id),
    from_location_id BIGINT       NOT NULL REFERENCES locations (id),
    to_location_id   BIGINT       NOT NULL REFERENCES locations (id),
    shift_id         BIGINT       REFERENCES shifts (id),
    trip_date        DATE         NOT NULL,
    start_time       TIME,
    end_time         TIME,
    status           VARCHAR(20)  NOT NULL DEFAULT 'PLANNED',
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_trips_driver      ON trips (driver_id);
CREATE INDEX idx_trips_vehicle     ON trips (vehicle_id);
CREATE INDEX idx_trips_route       ON trips (route_id);
CREATE INDEX idx_trips_date        ON trips (trip_date);
CREATE INDEX idx_trips_from_loc    ON trips (from_location_id);
CREATE INDEX idx_trips_to_loc      ON trips (to_location_id);
-- Supports "last trip per vehicle" query used in availability check
CREATE INDEX idx_trips_vehicle_date_time ON trips (vehicle_id, trip_date DESC, start_time DESC);

-- -----------------------------------------------------------------------------
-- 3. Order pre-dispatch columns
--    Orders now created before dispatch, so shift_id is nullable until dispatched.
--    Add source location and requested time window to the order.
-- -----------------------------------------------------------------------------
ALTER TABLE orders
    ALTER COLUMN shift_id DROP NOT NULL,
    ADD COLUMN source_location_id    BIGINT REFERENCES locations(id),
    ADD COLUMN requested_date        DATE,
    ADD COLUMN requested_start_time  TIME,
    ADD COLUMN requested_end_time    TIME;

-- Link each Trip to the order it fulfils (null for ad-hoc/pre-order trips).
ALTER TABLE trips ADD COLUMN order_id BIGINT REFERENCES orders(id);

CREATE INDEX idx_trips_order ON trips(order_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_source_location ON orders(source_location_id);

-- Development data removed from migrations.
-- Run ./gradlew :app:seedDb to load development data.
