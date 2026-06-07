-- =============================================================================
-- SEED DATA — development / QA use only
-- Applied on demand via: ./gradlew :app:bootRun --args='--spring.profiles.active=seed'
-- Never runs automatically. Safe to re-run (uses INSERT ... WHERE NOT EXISTS guards
-- where necessary, or idempotent UPDATEs).
--
-- Requires V1–V9 migrations to have already run (schema must exist).
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. New locations (3 → total 9)
-- -----------------------------------------------------------------------------
INSERT INTO locations (name, address, type, latitude, longitude, created_at, updated_at)
SELECT * FROM (VALUES
  ('Hyderabad Terminal', 'HPCL Depot, Mallapur, Hyderabad, TS',    'TERMINAL', 17.385044, 78.486671, now(), now()),
  ('Ahmedabad Hub',      'IOC Depot, Naroda, Ahmedabad, GJ',        'HUB',      23.022505, 72.571362, now(), now()),
  ('Jaipur Terminal',    'BPCL Depot, Sitapura RIICO, Jaipur, RJ', 'TERMINAL', 26.772677, 75.840080, now(), now())
) AS v(name, address, type, latitude, longitude, created_at, updated_at)
WHERE NOT EXISTS (SELECT 1 FROM locations l WHERE l.name = v.name);

-- -----------------------------------------------------------------------------
-- 2. New product (1 → total 3)
-- -----------------------------------------------------------------------------
INSERT INTO products (name, description, created_at, updated_at)
SELECT 'LPG', 'Liquefied petroleum gas (autogas)', now(), now()
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'LPG');

-- -----------------------------------------------------------------------------
-- 3. New vehicles (25 — total 30 across all source locations)
-- -----------------------------------------------------------------------------
INSERT INTO vehicles (plate_number, model, capacity, status, created_at, updated_at)
SELECT plate_number, model, capacity, status, now(), now()
FROM (VALUES
  -- Mumbai Terminal (8 — this source location currently has zero vehicles after V9)
  ('MH01KA0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('MH01KA0002', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('MH01KA0003', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  ('MH01KA0004', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  ('MH01KA0005', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('MH01KA0006', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('MH01KA0007', 'Tata Prima 4028.S',     14000.00, 'AVAILABLE'),
  ('MH01KA0008', 'Eicher Pro 6025',        6000.00, 'AVAILABLE'),
  -- Nashik Hub (2 — leg 2 pool for Mumbai–Nagpur via Nashik)
  ('MH15NA0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('MH15NA0002', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  -- Nagpur Terminal (2 — leg 2 pool for Hyderabad–Delhi via Nagpur)
  ('MH40NA0001', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('MH40NA0002', 'Tata Prima 4028.S',     14000.00, 'AVAILABLE'),
  -- Bhopal Hub (1 — leg 2 pool for Nagpur–Delhi via Bhopal)
  ('MP09BH0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  -- Delhi Terminal (2 — Delhi–Jaipur Direct source)
  ('DL01DL0001', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('DL01DL0002', 'Tata Prima 4028.S',     14000.00, 'AVAILABLE'),
  -- Pune Terminal (2 — Pune–Hyderabad Direct source)
  ('MH12PT0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('MH12PT0002', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  -- Hyderabad Terminal (5 — Hyderabad-origin routes)
  ('TS09HY0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('TS09HY0002', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('TS09HY0003', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  ('TS09HY0004', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('TS09HY0005', 'Tata Prima 4028.S',     14000.00, 'AVAILABLE'),
  -- Ahmedabad Hub (2 — leg 2 pool for Mumbai–Delhi via Ahmedabad)
  ('GJ01AH0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('GJ01AH0002', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  -- Jaipur Terminal (1 — seeded for future return trips)
  ('RJ14JP0001', 'Eicher Pro 6025',        6000.00, 'AVAILABLE')
) AS v(plate_number, model, capacity, status)
WHERE NOT EXISTS (SELECT 1 FROM vehicles vv WHERE vv.plate_number = v.plate_number);

-- -----------------------------------------------------------------------------
-- 4. New users (15 DRIVER accounts; all passwords = BCrypt("password"))
-- -----------------------------------------------------------------------------
INSERT INTO users (email, password_hash, role, created_at, updated_at)
SELECT email, '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'DRIVER', now(), now()
FROM (VALUES
  ('anil.deshmukh@gmail.com'),
  ('pravin.joshi@gmail.com'),
  ('nikhil.patil@gmail.com'),
  ('manish.shah@gmail.com'),
  ('rajesh.patel@gmail.com'),
  ('venkat.reddy@gmail.com'),
  ('krishna.rao@gmail.com'),
  ('srinivas.murthy@gmail.com'),
  ('santosh.kulkarni@gmail.com'),
  ('ganesh.meshram@gmail.com'),
  ('rajan.kapoor@gmail.com'),
  ('surinder.singh@gmail.com'),
  ('deepak.wagh@gmail.com'),
  ('mahesh.sharma@gmail.com'),
  ('paresh.modi@gmail.com')
) AS v(email)
WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.email = v.email);

-- -----------------------------------------------------------------------------
-- 5. New drivers linked to users above
-- -----------------------------------------------------------------------------
INSERT INTO drivers (name, license_number, phone, status, user_id, created_at, updated_at)
SELECT name, lic, phone, 'ACTIVE', u.id, now(), now()
FROM (VALUES
  ('Anil Deshmukh',    'MH-LIC-006', '9821006006', 'anil.deshmukh@gmail.com'),
  ('Pravin Joshi',     'MH-LIC-007', '9821007007', 'pravin.joshi@gmail.com'),
  ('Nikhil Patil',     'MH-LIC-008', '9821008008', 'nikhil.patil@gmail.com'),
  ('Manish Shah',      'GJ-LIC-001', '9821009009', 'manish.shah@gmail.com'),
  ('Rajesh Patel',     'GJ-LIC-002', '9821010010', 'rajesh.patel@gmail.com'),
  ('Venkat Reddy',     'TS-LIC-001', '9821011011', 'venkat.reddy@gmail.com'),
  ('Krishna Rao',      'TS-LIC-002', '9821012012', 'krishna.rao@gmail.com'),
  ('Srinivas Murthy',  'TS-LIC-003', '9821013013', 'srinivas.murthy@gmail.com'),
  ('Santosh Kulkarni', 'MH-LIC-009', '9821014014', 'santosh.kulkarni@gmail.com'),
  ('Ganesh Meshram',   'MH-LIC-010', '9821015015', 'ganesh.meshram@gmail.com'),
  ('Rajan Kapoor',     'DL-LIC-001', '9821016016', 'rajan.kapoor@gmail.com'),
  ('Surinder Singh',   'DL-LIC-002', '9821017017', 'surinder.singh@gmail.com'),
  ('Deepak Wagh',      'MH-LIC-011', '9821018018', 'deepak.wagh@gmail.com'),
  ('Mahesh Sharma',    'RJ-LIC-001', '9821019019', 'mahesh.sharma@gmail.com'),
  ('Paresh Modi',      'GJ-LIC-003', '9821020020', 'paresh.modi@gmail.com')
) AS v(name, lic, phone, email)
JOIN users u ON u.email = v.email
WHERE NOT EXISTS (SELECT 1 FROM drivers d WHERE d.license_number = v.lic);

-- -----------------------------------------------------------------------------
-- 6. Hub assignments for new drivers
-- -----------------------------------------------------------------------------
UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Mumbai Terminal'
  AND d.license_number IN ('MH-LIC-006', 'MH-LIC-007', 'MH-LIC-008');

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Ahmedabad Hub'
  AND d.license_number IN ('GJ-LIC-001', 'GJ-LIC-002', 'GJ-LIC-003');

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Hyderabad Terminal'
  AND d.license_number IN ('TS-LIC-001', 'TS-LIC-002', 'TS-LIC-003');

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Nagpur Terminal'
  AND d.license_number IN ('MH-LIC-009', 'MH-LIC-010');

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Delhi Terminal'
  AND d.license_number IN ('DL-LIC-001', 'DL-LIC-002');

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Pune Terminal'
  AND d.license_number = 'MH-LIC-011';

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Jaipur Terminal'
  AND d.license_number = 'RJ-LIC-001';

-- -----------------------------------------------------------------------------
-- 7. Inventory — new locations × Diesel+Petrol, and LPG for all 9 locations
-- -----------------------------------------------------------------------------
INSERT INTO inventory (location_id, product_id, quantity_gallons, created_at, updated_at)
SELECT l.id, p.id, qty, now(), now()
FROM (VALUES
  -- New locations: Diesel + Petrol
  ('Hyderabad Terminal', 'Diesel',  45000.00),
  ('Hyderabad Terminal', 'Petrol',  25000.00),
  ('Ahmedabad Hub',      'Diesel',  28000.00),
  ('Ahmedabad Hub',      'Petrol',  15000.00),
  ('Jaipur Terminal',    'Diesel',  20000.00),
  ('Jaipur Terminal',    'Petrol',  12000.00),
  -- LPG for all 9 locations
  ('Mumbai Terminal',    'LPG',     40000.00),
  ('Nashik Hub',         'LPG',     15000.00),
  ('Nagpur Terminal',    'LPG',     25000.00),
  ('Pune Terminal',      'LPG',     20000.00),
  ('Bhopal Hub',         'LPG',     18000.00),
  ('Delhi Terminal',     'LPG',     30000.00),
  ('Hyderabad Terminal', 'LPG',     35000.00),
  ('Ahmedabad Hub',      'LPG',     20000.00),
  ('Jaipur Terminal',    'LPG',     12000.00)
) AS t(loc_name, prod_name, qty)
JOIN locations l ON l.name = t.loc_name
JOIN products  p ON p.name = t.prod_name
WHERE NOT EXISTS (
  SELECT 1 FROM inventory i WHERE i.location_id = l.id AND i.product_id = p.id
);

-- -----------------------------------------------------------------------------
-- 8. New routes (6 — total 10)
-- -----------------------------------------------------------------------------
INSERT INTO routes (name, source_id, hub_id, terminal_id, distance_km, multi_day, status, created_at, updated_at)
SELECT name, source_id, hub_id, terminal_id, dist, multi_day, 'ACTIVE', now(), now()
FROM (VALUES
  ('Mumbai–Ahmedabad Direct',   'Mumbai Terminal', 'Ahmedabad Hub',      'Ahmedabad Hub',       530.20, false),
  ('Mumbai–Delhi via Ahmedabad','Mumbai Terminal', 'Ahmedabad Hub',      'Delhi Terminal',     1400.60, true),
  ('Hyderabad–Nagpur Direct',   'Hyderabad Terminal','Nagpur Terminal',  'Nagpur Terminal',     490.80, false),
  ('Hyderabad–Delhi via Nagpur','Hyderabad Terminal','Nagpur Terminal',  'Delhi Terminal',     1250.40, true),
  ('Pune–Hyderabad Direct',     'Pune Terminal',   'Hyderabad Terminal', 'Hyderabad Terminal',  560.30, false),
  ('Delhi–Jaipur Direct',       'Delhi Terminal',  'Jaipur Terminal',   'Jaipur Terminal',     280.50, false)
) AS v(name, src_name, hub_name, term_name, dist, multi_day)
JOIN locations source_loc ON source_loc.name = v.src_name
JOIN locations hub_loc    ON hub_loc.name    = v.hub_name
JOIN locations term_loc   ON term_loc.name   = v.term_name
CROSS JOIN LATERAL (SELECT source_loc.id AS source_id, hub_loc.id AS hub_id, term_loc.id AS terminal_id) ids
WHERE NOT EXISTS (SELECT 1 FROM routes r WHERE r.name = v.name);

-- -----------------------------------------------------------------------------
-- 9. Driver assignments for new drivers
--    hub_location_id covers Tier 2 (hub = source); driver_assignments also covers
--    Tier 2 explicitly via the DriverAssignment table.
-- -----------------------------------------------------------------------------
INSERT INTO driver_assignments (location_id, driver_id, created_at, updated_at)
SELECT l.id, d.id, now(), now()
FROM (VALUES
  ('Mumbai Terminal',    'MH-LIC-006'),
  ('Mumbai Terminal',    'MH-LIC-007'),
  ('Mumbai Terminal',    'MH-LIC-008'),
  ('Ahmedabad Hub',      'GJ-LIC-001'),
  ('Ahmedabad Hub',      'GJ-LIC-002'),
  ('Ahmedabad Hub',      'GJ-LIC-003'),
  ('Hyderabad Terminal', 'TS-LIC-001'),
  ('Hyderabad Terminal', 'TS-LIC-002'),
  ('Hyderabad Terminal', 'TS-LIC-003'),
  ('Nagpur Terminal',    'MH-LIC-009'),
  ('Nagpur Terminal',    'MH-LIC-010'),
  ('Delhi Terminal',     'DL-LIC-001'),
  ('Delhi Terminal',     'DL-LIC-002'),
  ('Pune Terminal',      'MH-LIC-011'),
  ('Jaipur Terminal',    'RJ-LIC-001')
) AS t(loc_name, lic)
JOIN locations l ON l.name = t.loc_name
JOIN drivers   d ON d.license_number = t.lic
WHERE NOT EXISTS (
  SELECT 1 FROM driver_assignments da WHERE da.location_id = l.id AND da.driver_id = d.id
);

-- -----------------------------------------------------------------------------
-- 10. Shifts — new drivers: June + July 2026; existing drivers: July 2026
-- -----------------------------------------------------------------------------
DO $$
DECLARE
    rec       RECORD;
    d         DATE;
    driver_id BIGINT;
BEGIN
    -- New 15 drivers: June 1 – July 31 2026
    FOR rec IN (
        SELECT dr.id AS did
        FROM drivers dr
        WHERE dr.license_number IN (
            'MH-LIC-006','MH-LIC-007','MH-LIC-008',
            'GJ-LIC-001','GJ-LIC-002','GJ-LIC-003',
            'TS-LIC-001','TS-LIC-002','TS-LIC-003',
            'MH-LIC-009','MH-LIC-010',
            'DL-LIC-001','DL-LIC-002',
            'MH-LIC-011','RJ-LIC-001'
        )
    ) LOOP
        driver_id := rec.did;
        FOR d IN SELECT generate_series('2026-06-01'::date, '2026-07-31'::date, '1 day'::interval)::date LOOP
            IF EXTRACT(DOW FROM d) NOT IN (4, 5) THEN
                INSERT INTO shifts (driver_id, shift_date, start_time, end_time, status, created_at, updated_at)
                SELECT driver_id, d, '07:00', '17:00', 'SCHEDULED', now(), now()
                WHERE NOT EXISTS (SELECT 1 FROM shifts s2 WHERE s2.driver_id = driver_id AND s2.shift_date = d);
            END IF;
        END LOOP;
    END LOOP;

    -- Existing 5 drivers: July 2026 only (V9 already created June for them)
    FOR rec IN (
        SELECT dr.id AS did
        FROM drivers dr
        WHERE dr.license_number IN ('MH-LIC-001','MH-LIC-002','MH-LIC-003','MH-LIC-004','MP-LIC-005')
    ) LOOP
        driver_id := rec.did;
        FOR d IN SELECT generate_series('2026-07-01'::date, '2026-07-31'::date, '1 day'::interval)::date LOOP
            IF EXTRACT(DOW FROM d) NOT IN (4, 5) THEN
                INSERT INTO shifts (driver_id, shift_date, start_time, end_time, status, created_at, updated_at)
                SELECT driver_id, d, '07:00', '17:00', 'SCHEDULED', now(), now()
                WHERE NOT EXISTS (SELECT 1 FROM shifts s2 WHERE s2.driver_id = driver_id AND s2.shift_date = d);
            END IF;
        END LOOP;
    END LOOP;
END $$;

-- -----------------------------------------------------------------------------
-- 11. Seed trips — establish each new vehicle's "last known position"
--
--     findAvailableVehiclesAt selects vehicles whose most-recent non-cancelled
--     trip ended at the requested source location. A vehicle with NO trips is
--     invisible to the dispatch engine — these rows are mandatory.
--
--     route_id uses 'Mumbai–Nashik Direct' as a valid FK placeholder; the
--     dispatch engine does not validate that from/to match the route's direction.
--     Driver: Arjun (MH-LIC-001). Date: 2026-05-25 (before all V9 trips).
-- -----------------------------------------------------------------------------
INSERT INTO trips (route_id, driver_id, vehicle_id, from_location_id, to_location_id,
                   trip_date, start_time, end_time, status, order_id, created_at, updated_at)
SELECT
    (SELECT id FROM routes  WHERE name = 'Mumbai–Nashik Direct'),
    (SELECT id FROM drivers WHERE license_number = 'MH-LIC-001'),
    v.id, lf.id, lt.id,
    '2026-05-25', '07:00', '17:00', 'COMPLETED', NULL, now(), now()
FROM (VALUES
    ('MH01KA0001', 'Nashik Hub',      'Mumbai Terminal'),
    ('MH01KA0002', 'Nashik Hub',      'Mumbai Terminal'),
    ('MH01KA0003', 'Nashik Hub',      'Mumbai Terminal'),
    ('MH01KA0004', 'Nashik Hub',      'Mumbai Terminal'),
    ('MH01KA0005', 'Nashik Hub',      'Mumbai Terminal'),
    ('MH01KA0006', 'Nashik Hub',      'Mumbai Terminal'),
    ('MH01KA0007', 'Nashik Hub',      'Mumbai Terminal'),
    ('MH01KA0008', 'Nashik Hub',      'Mumbai Terminal'),
    ('MH15NA0001', 'Mumbai Terminal', 'Nashik Hub'),
    ('MH15NA0002', 'Mumbai Terminal', 'Nashik Hub'),
    ('MH40NA0001', 'Nashik Hub',      'Nagpur Terminal'),
    ('MH40NA0002', 'Nashik Hub',      'Nagpur Terminal'),
    ('MP09BH0001', 'Nagpur Terminal', 'Bhopal Hub'),
    ('DL01DL0001', 'Bhopal Hub',      'Delhi Terminal'),
    ('DL01DL0002', 'Bhopal Hub',      'Delhi Terminal'),
    ('MH12PT0001', 'Mumbai Terminal', 'Pune Terminal'),
    ('MH12PT0002', 'Mumbai Terminal', 'Pune Terminal'),
    ('TS09HY0001', 'Nagpur Terminal', 'Hyderabad Terminal'),
    ('TS09HY0002', 'Nagpur Terminal', 'Hyderabad Terminal'),
    ('TS09HY0003', 'Nagpur Terminal', 'Hyderabad Terminal'),
    ('TS09HY0004', 'Nagpur Terminal', 'Hyderabad Terminal'),
    ('TS09HY0005', 'Nagpur Terminal', 'Hyderabad Terminal'),
    ('GJ01AH0001', 'Mumbai Terminal', 'Ahmedabad Hub'),
    ('GJ01AH0002', 'Mumbai Terminal', 'Ahmedabad Hub'),
    ('RJ14JP0001', 'Delhi Terminal',  'Jaipur Terminal')
) AS seed(plate, from_loc, to_loc)
JOIN vehicles  v  ON v.plate_number = seed.plate
JOIN locations lf ON lf.name = seed.from_loc
JOIN locations lt ON lt.name = seed.to_loc
WHERE NOT EXISTS (
    SELECT 1 FROM trips t
    WHERE t.vehicle_id = v.id AND t.trip_date = '2026-05-25'
);
