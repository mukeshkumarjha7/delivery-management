-- =============================================================================
-- SEED DATA — development / QA use only
-- Applied on demand via: ./gradlew :app:seedDb
-- Never runs automatically. Safe to re-run (all statements are idempotent).
-- Requires V1–V9 migrations to have already run (schema must exist).
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. Locations (9 total)
-- -----------------------------------------------------------------------------
INSERT INTO locations (name, address, type, latitude, longitude, created_at, updated_at)
SELECT * FROM (VALUES
  ('Mumbai Terminal',    'BPCL Depot, Mahul, Mumbai, MH',             'TERMINAL', 19.076000, 72.877700, now(), now()),
  ('Nashik Hub',         'HP Depot, Satpur MIDC, Nashik, MH',         'HUB',      19.997500, 73.789800, now(), now()),
  ('Nagpur Terminal',    'IOC Depot, Hingna Road, Nagpur, MH',        'TERMINAL', 21.145800, 79.088200, now(), now()),
  ('Pune Terminal',      'BPCL Depot, Hadapsar, Pune, MH',            'TERMINAL', 18.520400, 73.856700, now(), now()),
  ('Bhopal Hub',         'HP Depot, Govindpura MIDC, Bhopal, MP',     'HUB',      23.259900, 77.412600, now(), now()),
  ('Delhi Terminal',     'IOC Depot, Shakurbasti, Delhi, DL',         'TERMINAL', 28.704100, 77.102500, now(), now()),
  ('Hyderabad Terminal', 'HPCL Depot, Mallapur, Hyderabad, TS',       'TERMINAL', 17.385044, 78.486671, now(), now()),
  ('Ahmedabad Hub',      'IOC Depot, Naroda, Ahmedabad, GJ',          'HUB',      23.022505, 72.571362, now(), now()),
  ('Jaipur Terminal',    'BPCL Depot, Sitapura RIICO, Jaipur, RJ',    'TERMINAL', 26.772677, 75.840080, now(), now())
) AS v(name, address, type, latitude, longitude, created_at, updated_at)
WHERE NOT EXISTS (SELECT 1 FROM locations l WHERE l.name = v.name);

-- -----------------------------------------------------------------------------
-- 2. Products (3 total)
-- -----------------------------------------------------------------------------
INSERT INTO products (name, description, created_at, updated_at)
SELECT name, description, now(), now()
FROM (VALUES
  ('Diesel', 'High-speed diesel (HSD)'),
  ('Petrol', 'Motor spirit (MS) unleaded'),
  ('LPG',    'Liquefied petroleum gas (autogas)')
) AS v(name, description)
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = v.name);

-- -----------------------------------------------------------------------------
-- 3. Vehicles (30 total)
-- -----------------------------------------------------------------------------
INSERT INTO vehicles (plate_number, model, capacity, status, created_at, updated_at)
SELECT plate_number, model, capacity, status, now(), now()
FROM (VALUES
  -- Original 5
  ('MH12AB1234', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('MH14CD5678', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  ('DL01EF9012', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('MH43GH7890', 'Tata Prima 4028.S',     14000.00, 'AVAILABLE'),
  ('MP09IJ3456', 'Eicher Pro 6025',        6000.00, 'AVAILABLE'),
  -- Mumbai Terminal (8)
  ('MH01KA0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('MH01KA0002', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('MH01KA0003', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  ('MH01KA0004', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  ('MH01KA0005', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('MH01KA0006', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('MH01KA0007', 'Tata Prima 4028.S',     14000.00, 'AVAILABLE'),
  ('MH01KA0008', 'Eicher Pro 6025',        6000.00, 'AVAILABLE'),
  -- Nashik Hub (2)
  ('MH15NA0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('MH15NA0002', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  -- Nagpur Terminal (2)
  ('MH40NA0001', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('MH40NA0002', 'Tata Prima 4028.S',     14000.00, 'AVAILABLE'),
  -- Bhopal Hub (1)
  ('MP09BH0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  -- Delhi Terminal (2)
  ('DL01DL0001', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('DL01DL0002', 'Tata Prima 4028.S',     14000.00, 'AVAILABLE'),
  -- Pune Terminal (2)
  ('MH12PT0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('MH12PT0002', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  -- Hyderabad Terminal (5)
  ('TS09HY0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('TS09HY0002', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('TS09HY0003', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  ('TS09HY0004', 'BharatBenz 3523R',      12000.00, 'AVAILABLE'),
  ('TS09HY0005', 'Tata Prima 4028.S',     14000.00, 'AVAILABLE'),
  -- Ahmedabad Hub (2)
  ('GJ01AH0001', 'Tata LPT 2518',         10000.00, 'AVAILABLE'),
  ('GJ01AH0002', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE'),
  -- Jaipur Terminal (1)
  ('RJ14JP0001', 'Eicher Pro 6025',        6000.00, 'AVAILABLE')
) AS v(plate_number, model, capacity, status)
WHERE NOT EXISTS (SELECT 1 FROM vehicles vv WHERE vv.plate_number = v.plate_number);

-- -----------------------------------------------------------------------------
-- 4. Users (21 total — 1 admin + 20 drivers; password = BCrypt("password"))
-- -----------------------------------------------------------------------------
INSERT INTO users (id, email, password_hash, role, created_at, updated_at)
SELECT v.id, v.email, '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', v.role, now(), now()
FROM (VALUES
  ( 1, 'rajesh.kumar@gmail.com',    'ADMIN'),
  ( 2, 'arjun.sharma@gmail.com',    'DRIVER'),
  ( 3, 'rohit.patel@gmail.com',     'DRIVER'),
  ( 4, 'vikram.singh@gmail.com',    'DRIVER'),
  ( 5, 'suresh.rao@gmail.com',      'DRIVER'),
  ( 6, 'ramesh.yadav@gmail.com',    'DRIVER'),
  ( 7, 'anil.deshmukh@gmail.com',   'DRIVER'),
  ( 8, 'pravin.joshi@gmail.com',    'DRIVER'),
  ( 9, 'nikhil.patil@gmail.com',    'DRIVER'),
  (10, 'manish.shah@gmail.com',     'DRIVER'),
  (11, 'rajesh.patel@gmail.com',    'DRIVER'),
  (12, 'venkat.reddy@gmail.com',    'DRIVER'),
  (13, 'krishna.rao@gmail.com',     'DRIVER'),
  (14, 'srinivas.murthy@gmail.com', 'DRIVER'),
  (15, 'santosh.kulkarni@gmail.com','DRIVER'),
  (16, 'ganesh.meshram@gmail.com',  'DRIVER'),
  (17, 'rajan.kapoor@gmail.com',    'DRIVER'),
  (18, 'surinder.singh@gmail.com',  'DRIVER'),
  (19, 'deepak.wagh@gmail.com',     'DRIVER'),
  (20, 'mahesh.sharma@gmail.com',   'DRIVER'),
  (21, 'paresh.modi@gmail.com',     'DRIVER')
) AS v(id, email, role)
WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.email = v.email);

SELECT setval('users_id_seq', (SELECT MAX(id) FROM users));

-- -----------------------------------------------------------------------------
-- 5. Drivers (20 total)
-- -----------------------------------------------------------------------------
INSERT INTO drivers (name, license_number, phone, status, user_id, created_at, updated_at)
SELECT name, lic, phone, 'ACTIVE', u.id, now(), now()
FROM (VALUES
  ('Arjun Sharma',    'MH-LIC-001', '9821001001', 'arjun.sharma@gmail.com'),
  ('Rohit Patel',     'MH-LIC-002', '9821002002', 'rohit.patel@gmail.com'),
  ('Vikram Singh',    'MH-LIC-003', '9821003003', 'vikram.singh@gmail.com'),
  ('Suresh Rao',      'MH-LIC-004', '9821004004', 'suresh.rao@gmail.com'),
  ('Ramesh Yadav',    'MP-LIC-005', '9821005005', 'ramesh.yadav@gmail.com'),
  ('Anil Deshmukh',   'MH-LIC-006', '9821006006', 'anil.deshmukh@gmail.com'),
  ('Pravin Joshi',    'MH-LIC-007', '9821007007', 'pravin.joshi@gmail.com'),
  ('Nikhil Patil',    'MH-LIC-008', '9821008008', 'nikhil.patil@gmail.com'),
  ('Manish Shah',     'GJ-LIC-001', '9821009009', 'manish.shah@gmail.com'),
  ('Rajesh Patel',    'GJ-LIC-002', '9821010010', 'rajesh.patel@gmail.com'),
  ('Venkat Reddy',    'TS-LIC-001', '9821011011', 'venkat.reddy@gmail.com'),
  ('Krishna Rao',     'TS-LIC-002', '9821012012', 'krishna.rao@gmail.com'),
  ('Srinivas Murthy', 'TS-LIC-003', '9821013013', 'srinivas.murthy@gmail.com'),
  ('Santosh Kulkarni','MH-LIC-009', '9821014014', 'santosh.kulkarni@gmail.com'),
  ('Ganesh Meshram',  'MH-LIC-010', '9821015015', 'ganesh.meshram@gmail.com'),
  ('Rajan Kapoor',    'DL-LIC-001', '9821016016', 'rajan.kapoor@gmail.com'),
  ('Surinder Singh',  'DL-LIC-002', '9821017017', 'surinder.singh@gmail.com'),
  ('Deepak Wagh',     'MH-LIC-011', '9821018018', 'deepak.wagh@gmail.com'),
  ('Mahesh Sharma',   'RJ-LIC-001', '9821019019', 'mahesh.sharma@gmail.com'),
  ('Paresh Modi',     'GJ-LIC-003', '9821020020', 'paresh.modi@gmail.com')
) AS v(name, lic, phone, email)
JOIN users u ON u.email = v.email
WHERE NOT EXISTS (SELECT 1 FROM drivers d WHERE d.license_number = v.lic);

-- -----------------------------------------------------------------------------
-- 6. Hub assignments (all 20 drivers)
-- -----------------------------------------------------------------------------
UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Mumbai Terminal'
  AND d.license_number IN ('MH-LIC-001','MH-LIC-003','MH-LIC-006','MH-LIC-007','MH-LIC-008');

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Nashik Hub'
  AND d.license_number = 'MH-LIC-002';

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Nagpur Terminal'
  AND d.license_number IN ('MH-LIC-004','MH-LIC-009','MH-LIC-010');

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Bhopal Hub'
  AND d.license_number = 'MP-LIC-005';

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Ahmedabad Hub'
  AND d.license_number IN ('GJ-LIC-001','GJ-LIC-002','GJ-LIC-003');

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Hyderabad Terminal'
  AND d.license_number IN ('TS-LIC-001','TS-LIC-002','TS-LIC-003');

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Delhi Terminal'
  AND d.license_number IN ('DL-LIC-001','DL-LIC-002');

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Pune Terminal'
  AND d.license_number = 'MH-LIC-011';

UPDATE drivers d SET hub_location_id = l.id
  FROM locations l WHERE l.name = 'Jaipur Terminal'
  AND d.license_number = 'RJ-LIC-001';

-- -----------------------------------------------------------------------------
-- 7. Inventory (27 total — 9 locations × Diesel+Petrol except LPG for all 9)
-- -----------------------------------------------------------------------------
INSERT INTO inventory (location_id, product_id, quantity_gallons, created_at, updated_at)
SELECT l.id, p.id, qty, now(), now()
FROM (VALUES
  ('Mumbai Terminal',    'Diesel',  50000.00),
  ('Mumbai Terminal',    'Petrol',  30000.00),
  ('Mumbai Terminal',    'LPG',     40000.00),
  ('Nashik Hub',         'Diesel',  20000.00),
  ('Nashik Hub',         'Petrol',  12000.00),
  ('Nashik Hub',         'LPG',     15000.00),
  ('Nagpur Terminal',    'Diesel',  35000.00),
  ('Nagpur Terminal',    'Petrol',  18000.00),
  ('Nagpur Terminal',    'LPG',     25000.00),
  ('Pune Terminal',      'Diesel',  25000.00),
  ('Pune Terminal',      'Petrol',  15000.00),
  ('Pune Terminal',      'LPG',     20000.00),
  ('Bhopal Hub',         'Diesel',  22000.00),
  ('Bhopal Hub',         'Petrol',  10000.00),
  ('Bhopal Hub',         'LPG',     18000.00),
  ('Delhi Terminal',     'Diesel',  40000.00),
  ('Delhi Terminal',     'Petrol',  20000.00),
  ('Delhi Terminal',     'LPG',     30000.00),
  ('Hyderabad Terminal', 'Diesel',  45000.00),
  ('Hyderabad Terminal', 'Petrol',  25000.00),
  ('Hyderabad Terminal', 'LPG',     35000.00),
  ('Ahmedabad Hub',      'Diesel',  28000.00),
  ('Ahmedabad Hub',      'Petrol',  15000.00),
  ('Ahmedabad Hub',      'LPG',     20000.00),
  ('Jaipur Terminal',    'Diesel',  20000.00),
  ('Jaipur Terminal',    'Petrol',  12000.00),
  ('Jaipur Terminal',    'LPG',     12000.00)
) AS t(loc_name, prod_name, qty)
JOIN locations l ON l.name = t.loc_name
JOIN products  p ON p.name = t.prod_name
WHERE NOT EXISTS (
  SELECT 1 FROM inventory i WHERE i.location_id = l.id AND i.product_id = p.id
);

-- -----------------------------------------------------------------------------
-- 8. Routes (10 total)
-- -----------------------------------------------------------------------------
INSERT INTO routes (name, source_id, hub_id, terminal_id, distance_km, multi_day, status, created_at, updated_at)
SELECT v.name, ids.source_id, ids.hub_id, ids.terminal_id, v.dist, v.multi_day, 'ACTIVE', now(), now()
FROM (VALUES
  ('Mumbai–Nashik Direct',       'Mumbai Terminal',    'Nashik Hub',          'Nashik Hub',           167.30, false),
  ('Mumbai–Nagpur via Nashik',   'Mumbai Terminal',    'Nashik Hub',          'Nagpur Terminal',      830.50, true),
  ('Mumbai–Pune Direct',         'Mumbai Terminal',    'Nashik Hub',          'Pune Terminal',        148.60, false),
  ('Nagpur–Delhi via Bhopal',    'Nagpur Terminal',    'Bhopal Hub',          'Delhi Terminal',      1098.40, true),
  ('Mumbai–Ahmedabad Direct',    'Mumbai Terminal',    'Ahmedabad Hub',       'Ahmedabad Hub',        530.20, false),
  ('Mumbai–Delhi via Ahmedabad', 'Mumbai Terminal',    'Ahmedabad Hub',       'Delhi Terminal',      1400.60, true),
  ('Hyderabad–Nagpur Direct',    'Hyderabad Terminal', 'Nagpur Terminal',     'Nagpur Terminal',      490.80, false),
  ('Hyderabad–Delhi via Nagpur', 'Hyderabad Terminal', 'Nagpur Terminal',     'Delhi Terminal',      1250.40, true),
  ('Pune–Hyderabad Direct',      'Pune Terminal',      'Hyderabad Terminal',  'Hyderabad Terminal',   560.30, false),
  ('Delhi–Jaipur Direct',        'Delhi Terminal',     'Jaipur Terminal',     'Jaipur Terminal',      280.50, false)
) AS v(name, src_name, hub_name, term_name, dist, multi_day)
JOIN locations source_loc ON source_loc.name = v.src_name
JOIN locations hub_loc    ON hub_loc.name    = v.hub_name
JOIN locations term_loc   ON term_loc.name   = v.term_name
CROSS JOIN LATERAL (SELECT source_loc.id AS source_id, hub_loc.id AS hub_id, term_loc.id AS terminal_id) ids
WHERE NOT EXISTS (SELECT 1 FROM routes r WHERE r.name = v.name);

-- -----------------------------------------------------------------------------
-- 9. Driver assignments (23 total)
-- -----------------------------------------------------------------------------
INSERT INTO driver_assignments (location_id, driver_id, created_at, updated_at)
SELECT l.id, d.id, now(), now()
FROM (VALUES
  ('Mumbai Terminal',    'MH-LIC-001'),
  ('Mumbai Terminal',    'MH-LIC-003'),
  ('Nashik Hub',         'MH-LIC-001'),
  ('Nashik Hub',         'MH-LIC-002'),
  ('Nagpur Terminal',    'MH-LIC-003'),
  ('Nagpur Terminal',    'MH-LIC-004'),
  ('Bhopal Hub',         'MH-LIC-004'),
  ('Bhopal Hub',         'MP-LIC-005'),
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
-- 10. Shifts (Jun–Jul 2026, all 20 drivers, Mon/Tue/Wed/Sat/Sun only)
-- -----------------------------------------------------------------------------
INSERT INTO shifts (driver_id, shift_date, start_time, end_time, status, created_at, updated_at)
SELECT d.id, gs::date, '07:00', '17:00', 'SCHEDULED', now(), now()
FROM drivers d
CROSS JOIN generate_series('2026-06-01'::date, '2026-07-31'::date, '1 day'::interval) AS gs
WHERE d.license_number IN (
    'MH-LIC-001','MH-LIC-002','MH-LIC-003','MH-LIC-004','MP-LIC-005',
    'MH-LIC-006','MH-LIC-007','MH-LIC-008',
    'GJ-LIC-001','GJ-LIC-002','GJ-LIC-003',
    'TS-LIC-001','TS-LIC-002','TS-LIC-003',
    'MH-LIC-009','MH-LIC-010',
    'DL-LIC-001','DL-LIC-002',
    'MH-LIC-011','RJ-LIC-001'
)
AND EXTRACT(DOW FROM gs::date) NOT IN (4, 5)
AND NOT EXISTS (SELECT 1 FROM shifts s2 WHERE s2.driver_id = d.id AND s2.shift_date = gs::date);

-- -----------------------------------------------------------------------------
-- 11. Trips — establish "last known position" for driver and vehicle availability
-- -----------------------------------------------------------------------------

-- Original 5 drivers: positioning trips (May 2026)
INSERT INTO trips (route_id, driver_id, vehicle_id, from_location_id, to_location_id,
                   trip_date, start_time, end_time, status, order_id, created_at, updated_at)
SELECT r.id, d.id, v.id, lf.id, lt.id,
       seed.trip_date::date, seed.start_time::time, seed.end_time::time, 'COMPLETED', NULL, now(), now()
FROM (VALUES
  ('MH-LIC-001', 'MH12AB1234', 'Mumbai Terminal', 'Nashik Hub',     'Mumbai–Nashik Direct',    '2026-05-30', '07:00', '13:00'),
  ('MH-LIC-002', 'MH14CD5678', 'Nashik Hub',      'Nagpur Terminal','Mumbai–Nagpur via Nashik', '2026-05-30', '07:00', '17:00'),
  ('MH-LIC-003', 'DL01EF9012', 'Mumbai Terminal', 'Pune Terminal',  'Mumbai–Pune Direct',       '2026-05-31', '08:00', '12:00'),
  ('MH-LIC-004', 'MH43GH7890', 'Nagpur Terminal', 'Bhopal Hub',     'Nagpur–Delhi via Bhopal',  '2026-05-30', '07:00', '13:00'),
  ('MP-LIC-005', 'MP09IJ3456', 'Bhopal Hub',      'Delhi Terminal', 'Nagpur–Delhi via Bhopal',  '2026-05-31', '07:00', '19:00')
) AS seed(lic, plate, from_loc, to_loc, route_name, trip_date, start_time, end_time)
JOIN drivers   d  ON d.license_number = seed.lic
JOIN vehicles  v  ON v.plate_number   = seed.plate
JOIN locations lf ON lf.name          = seed.from_loc
JOIN locations lt ON lt.name          = seed.to_loc
JOIN routes    r  ON r.name           = seed.route_name
WHERE NOT EXISTS (
  SELECT 1 FROM trips t WHERE t.driver_id = d.id AND t.trip_date = seed.trip_date::date
);

-- New 25 vehicles: positioning trips (2026-05-25)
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
JOIN locations lf ON lf.name        = seed.from_loc
JOIN locations lt ON lt.name        = seed.to_loc
WHERE NOT EXISTS (
    SELECT 1 FROM trips t WHERE t.vehicle_id = v.id AND t.trip_date = '2026-05-25'
);
