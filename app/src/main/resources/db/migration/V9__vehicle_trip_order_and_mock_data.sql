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

-- -----------------------------------------------------------------------------
-- 4. Mock data — hub assignments, June 2026 shifts, and sample trips for dev/QA
--    Drivers created in V5; routes and locations also from V5.
-- -----------------------------------------------------------------------------

-- Hub assignments (driver ↔ home hub)
UPDATE drivers d SET hub_location_id = l.id
FROM locations l
WHERE l.name = 'Mumbai Terminal' AND d.license_number IN ('MH-LIC-001', 'MH-LIC-003');

UPDATE drivers d SET hub_location_id = l.id
FROM locations l
WHERE l.name = 'Nashik Hub' AND d.license_number = 'MH-LIC-002';

UPDATE drivers d SET hub_location_id = l.id
FROM locations l
WHERE l.name = 'Nagpur Terminal' AND d.license_number = 'MH-LIC-004';

UPDATE drivers d SET hub_location_id = l.id
FROM locations l
WHERE l.name = 'Bhopal Hub' AND d.license_number = 'MP-LIC-005';

-- Shifts — June 2026 working days (Thu/Fri off, 07:00–17:00)
DO $$
DECLARE
    rec RECORD;
    d   DATE;
    driver_id BIGINT;
BEGIN
    FOR rec IN (
        SELECT dr.id AS did, dr.license_number AS lic
        FROM drivers dr
        WHERE dr.license_number IN ('MH-LIC-001','MH-LIC-002','MH-LIC-003','MH-LIC-004','MP-LIC-005')
    ) LOOP
        driver_id := rec.did;
        FOR d IN SELECT generate_series('2026-06-01'::date, '2026-06-30'::date, '1 day'::interval)::date LOOP
            -- Skip Thursday (4) and Friday (5)
            IF EXTRACT(DOW FROM d) NOT IN (4, 5) THEN
                INSERT INTO shifts (driver_id, shift_date, start_time, end_time, status, created_at, updated_at)
                SELECT driver_id, d, '07:00', '17:00', 'SCHEDULED', now(), now()
                WHERE NOT EXISTS (
                    SELECT 1 FROM shifts s2
                    WHERE s2.driver_id = driver_id AND s2.shift_date = d
                );
            END IF;
        END LOOP;
    END LOOP;
END $$;

-- Sample completed trips (May 2026) — establish "last known position" for driver availability
-- Arjun (MH-LIC-001): Mumbai → Nashik on 2026-05-30
INSERT INTO trips (route_id, driver_id, vehicle_id, from_location_id, to_location_id,
                   trip_date, start_time, end_time, status, order_id, created_at, updated_at)
SELECT r.id, d.id, v.id, lf.id, lt.id,
       '2026-05-30', '07:00', '13:00', 'COMPLETED', NULL, now(), now()
FROM drivers d, vehicles v, locations lf, locations lt, routes r
WHERE d.license_number = 'MH-LIC-001'
  AND v.plate_number   = 'MH12AB1234'
  AND lf.name          = 'Mumbai Terminal'
  AND lt.name          = 'Nashik Hub'
  AND r.name           = 'Mumbai–Nashik Direct';

-- Rohit (MH-LIC-002): Nashik → Nagpur on 2026-05-30
INSERT INTO trips (route_id, driver_id, vehicle_id, from_location_id, to_location_id,
                   trip_date, start_time, end_time, status, order_id, created_at, updated_at)
SELECT r.id, d.id, v.id, lf.id, lt.id,
       '2026-05-30', '07:00', '17:00', 'COMPLETED', NULL, now(), now()
FROM drivers d, vehicles v, locations lf, locations lt, routes r
WHERE d.license_number = 'MH-LIC-002'
  AND v.plate_number   = 'MH14CD5678'
  AND lf.name          = 'Nashik Hub'
  AND lt.name          = 'Nagpur Terminal'
  AND r.name           = 'Mumbai–Nagpur via Nashik';

-- Vikram (MH-LIC-003): Mumbai → Pune on 2026-05-31
INSERT INTO trips (route_id, driver_id, vehicle_id, from_location_id, to_location_id,
                   trip_date, start_time, end_time, status, order_id, created_at, updated_at)
SELECT r.id, d.id, v.id, lf.id, lt.id,
       '2026-05-31', '08:00', '12:00', 'COMPLETED', NULL, now(), now()
FROM drivers d, vehicles v, locations lf, locations lt, routes r
WHERE d.license_number = 'MH-LIC-003'
  AND v.plate_number   = 'DL01EF9012'
  AND lf.name          = 'Mumbai Terminal'
  AND lt.name          = 'Pune Terminal'
  AND r.name           = 'Mumbai–Pune Direct';

-- Suresh (MH-LIC-004): Nagpur → Bhopal on 2026-05-30
INSERT INTO trips (route_id, driver_id, vehicle_id, from_location_id, to_location_id,
                   trip_date, start_time, end_time, status, order_id, created_at, updated_at)
SELECT r.id, d.id, v.id, lf.id, lt.id,
       '2026-05-30', '07:00', '13:00', 'COMPLETED', NULL, now(), now()
FROM drivers d, vehicles v, locations lf, locations lt, routes r
WHERE d.license_number = 'MH-LIC-004'
  AND v.plate_number   = 'MH43GH7890'
  AND lf.name          = 'Nagpur Terminal'
  AND lt.name          = 'Bhopal Hub'
  AND r.name           = 'Nagpur–Delhi via Bhopal';

-- Ramesh (MP-LIC-005): Bhopal → Delhi on 2026-05-31
INSERT INTO trips (route_id, driver_id, vehicle_id, from_location_id, to_location_id,
                   trip_date, start_time, end_time, status, order_id, created_at, updated_at)
SELECT r.id, d.id, v.id, lf.id, lt.id,
       '2026-05-31', '07:00', '19:00', 'COMPLETED', NULL, now(), now()
FROM drivers d, vehicles v, locations lf, locations lt, routes r
WHERE d.license_number = 'MP-LIC-005'
  AND v.plate_number   = 'MP09IJ3456'
  AND lf.name          = 'Bhopal Hub'
  AND lt.name          = 'Delhi Terminal'
  AND r.name           = 'Nagpur–Delhi via Bhopal';
