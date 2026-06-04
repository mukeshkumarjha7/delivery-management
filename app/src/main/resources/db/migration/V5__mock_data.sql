-- =============================================================================
-- MOCK DATA — development / QA use only
-- All passwords are BCrypt hash of: password
-- =============================================================================

-- ── Users ─────────────────────────────────────────────────────────────────────
INSERT INTO users (email, password_hash, role, created_at, updated_at) VALUES
  ('rajesh.kumar@gmail.com',  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'ADMIN',  now(), now()),
  ('arjun.sharma@gmail.com',  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'DRIVER', now(), now()),
  ('rohit.patel@gmail.com',   '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'DRIVER', now(), now()),
  ('vikram.singh@gmail.com',  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'DRIVER', now(), now()),
  ('suresh.rao@gmail.com',    '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'DRIVER', now(), now()),
  ('ramesh.yadav@gmail.com',  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'DRIVER', now(), now());

-- ── Locations ─────────────────────────────────────────────────────────────────
INSERT INTO locations (name, address, type, latitude, longitude, created_at, updated_at) VALUES
  ('Mumbai Terminal', 'BPCL Depot, Mahul, Mumbai, MH',         'TERMINAL', 19.076000, 72.877700, now(), now()),
  ('Nashik Hub',      'HP Depot, Satpur MIDC, Nashik, MH',     'HUB',      19.997500, 73.789800, now(), now()),
  ('Nagpur Terminal', 'IOC Depot, Hingna Road, Nagpur, MH',    'TERMINAL', 21.145800, 79.088200, now(), now()),
  ('Pune Terminal',   'BPCL Depot, Hadapsar, Pune, MH',        'TERMINAL', 18.520400, 73.856700, now(), now()),
  ('Bhopal Hub',      'HP Depot, Govindpura MIDC, Bhopal, MP', 'HUB',      23.259900, 77.412600, now(), now()),
  ('Delhi Terminal',  'IOC Depot, Shakurbasti, Delhi, DL',     'TERMINAL', 28.704100, 77.102500, now(), now());

-- ── Products ──────────────────────────────────────────────────────────────────
INSERT INTO products (name, description, created_at, updated_at) VALUES
  ('Diesel', 'High-speed diesel (HSD)',    now(), now()),
  ('Petrol', 'Motor spirit (MS) unleaded', now(), now());

-- ── Vehicles ──────────────────────────────────────────────────────────────────
INSERT INTO vehicles (plate_number, model, capacity, status, created_at, updated_at) VALUES
  ('MH12AB1234', 'Tata LPT 2518',         10000.00, 'AVAILABLE', now(), now()),
  ('MH14CD5678', 'Ashok Leyland 3518',     8000.00, 'AVAILABLE', now(), now()),
  ('DL01EF9012', 'BharatBenz 3523R',      12000.00, 'AVAILABLE', now(), now()),
  ('MH43GH7890', 'Tata Prima 4028.S',     14000.00, 'AVAILABLE', now(), now()),
  ('MP09IJ3456', 'Eicher Pro 6025',        6000.00, 'AVAILABLE', now(), now());

-- ── Drivers (linked to users) ─────────────────────────────────────────────────
INSERT INTO drivers (name, license_number, phone, status, user_id, created_at, updated_at)
SELECT 'Arjun Sharma', 'MH-LIC-001', '9821001001', 'ACTIVE', id, now(), now()
  FROM users WHERE email = 'arjun.sharma@gmail.com';

INSERT INTO drivers (name, license_number, phone, status, user_id, created_at, updated_at)
SELECT 'Rohit Patel',  'MH-LIC-002', '9821002002', 'ACTIVE', id, now(), now()
  FROM users WHERE email = 'rohit.patel@gmail.com';

INSERT INTO drivers (name, license_number, phone, status, user_id, created_at, updated_at)
SELECT 'Vikram Singh', 'MH-LIC-003', '9821003003', 'ACTIVE', id, now(), now()
  FROM users WHERE email = 'vikram.singh@gmail.com';

INSERT INTO drivers (name, license_number, phone, status, user_id, created_at, updated_at)
SELECT 'Suresh Rao',   'MH-LIC-004', '9821004004', 'ACTIVE', id, now(), now()
  FROM users WHERE email = 'suresh.rao@gmail.com';

INSERT INTO drivers (name, license_number, phone, status, user_id, created_at, updated_at)
SELECT 'Ramesh Yadav', 'MP-LIC-005', '9821005005', 'ACTIVE', id, now(), now()
  FROM users WHERE email = 'ramesh.yadav@gmail.com';

-- ── Inventory ─────────────────────────────────────────────────────────────────
INSERT INTO inventory (location_id, product_id, quantity_gallons, created_at, updated_at)
SELECT l.id, p.id, qty, now(), now()
FROM (VALUES
  ('Mumbai Terminal', 'Diesel', 50000.00),
  ('Mumbai Terminal', 'Petrol', 30000.00),
  ('Nashik Hub',      'Diesel', 20000.00),
  ('Nashik Hub',      'Petrol', 12000.00),
  ('Nagpur Terminal', 'Diesel', 35000.00),
  ('Nagpur Terminal', 'Petrol', 18000.00),
  ('Pune Terminal',   'Diesel', 25000.00),
  ('Pune Terminal',   'Petrol', 15000.00),
  ('Bhopal Hub',      'Diesel', 22000.00),
  ('Bhopal Hub',      'Petrol', 10000.00),
  ('Delhi Terminal',  'Diesel', 40000.00),
  ('Delhi Terminal',  'Petrol', 20000.00)
) AS t(loc_name, prod_name, qty)
JOIN locations l ON l.name = t.loc_name
JOIN products  p ON p.name = t.prod_name;

-- ── Driver assignments ────────────────────────────────────────────────────────
-- Arjun & Vikram cover Mumbai (source for routes 1, 2, 3)
-- Rohit covers Nashik Hub (source for Day 2 of route 2)
-- Suresh & Ramesh cover Nagpur Terminal (source for route 4)
-- Ramesh also covers Bhopal Hub (source for Day 2 of route 4)
INSERT INTO driver_assignments (location_id, driver_id, created_at, updated_at)
SELECT l.id, d.id, now(), now()
FROM (VALUES
  ('Mumbai Terminal', 'MH-LIC-001'),
  ('Mumbai Terminal', 'MH-LIC-003'),
  ('Nashik Hub',      'MH-LIC-001'),
  ('Nashik Hub',      'MH-LIC-002'),
  ('Nagpur Terminal', 'MH-LIC-004'),
  ('Nagpur Terminal', 'MH-LIC-003'),
  ('Bhopal Hub',      'MH-LIC-004'),
  ('Bhopal Hub',      'MP-LIC-005')
) AS t(loc_name, lic)
JOIN locations l ON l.name = t.loc_name
JOIN drivers   d ON d.license_number = t.lic;

-- ── Routes ────────────────────────────────────────────────────────────────────

-- 1. Mumbai → Nashik  (~167 km, single-day)
INSERT INTO routes (name, source_id, hub_id, terminal_id, distance_km, multi_day, status, created_at, updated_at)
VALUES (
  'Mumbai–Nashik Direct',
  (SELECT id FROM locations WHERE name = 'Mumbai Terminal'),
  (SELECT id FROM locations WHERE name = 'Nashik Hub'),
  (SELECT id FROM locations WHERE name = 'Nashik Hub'),
  167.30, false, 'ACTIVE', now(), now()
);

-- 2. Mumbai → Nagpur via Nashik Hub  (~830 km, multi-day)
--    Day 1: Mumbai → Nashik (~167 km)
--    Day 2: Nashik → Nagpur (~580 km)
INSERT INTO routes (name, source_id, hub_id, terminal_id, distance_km, multi_day, status, created_at, updated_at)
VALUES (
  'Mumbai–Nagpur via Nashik',
  (SELECT id FROM locations WHERE name = 'Mumbai Terminal'),
  (SELECT id FROM locations WHERE name = 'Nashik Hub'),
  (SELECT id FROM locations WHERE name = 'Nagpur Terminal'),
  830.50, true, 'ACTIVE', now(), now()
);

-- 3. Mumbai → Pune Direct  (~148 km, single-day)
INSERT INTO routes (name, source_id, hub_id, terminal_id, distance_km, multi_day, status, created_at, updated_at)
VALUES (
  'Mumbai–Pune Direct',
  (SELECT id FROM locations WHERE name = 'Mumbai Terminal'),
  (SELECT id FROM locations WHERE name = 'Nashik Hub'),
  (SELECT id FROM locations WHERE name = 'Pune Terminal'),
  148.60, false, 'ACTIVE', now(), now()
);

-- 4. Nagpur → Delhi via Bhopal Hub  (~1 100 km, multi-day)
--    Day 1: Nagpur → Bhopal (~360 km)
--    Day 2: Bhopal → Delhi (~740 km)
INSERT INTO routes (name, source_id, hub_id, terminal_id, distance_km, multi_day, status, created_at, updated_at)
VALUES (
  'Nagpur–Delhi via Bhopal',
  (SELECT id FROM locations WHERE name = 'Nagpur Terminal'),
  (SELECT id FROM locations WHERE name = 'Bhopal Hub'),
  (SELECT id FROM locations WHERE name = 'Delhi Terminal'),
  1098.40, true, 'ACTIVE', now(), now()
);
