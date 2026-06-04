-- Reference data: hubs and terminals
CREATE TABLE locations (
    id         BIGSERIAL    PRIMARY KEY,
    name       VARCHAR(255) NOT NULL UNIQUE,
    address    VARCHAR(500),
    type       VARCHAR(20)  NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Reference data: fuel products (Diesel, Petrol, etc.)
CREATE TABLE products (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Driver shifts: one vehicle per driver per day
-- Unique constraint prevents double-booking a vehicle on the same date
CREATE TABLE shifts (
    id         BIGSERIAL PRIMARY KEY,
    driver_id  BIGINT    NOT NULL REFERENCES drivers (id),
    vehicle_id BIGINT    NOT NULL REFERENCES vehicles (id),
    shift_date DATE      NOT NULL,
    status     VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_shifts_vehicle_date UNIQUE (vehicle_id, shift_date)
);

-- Inventory at a location for a product
CREATE TABLE inventory (
    id               BIGSERIAL      PRIMARY KEY,
    location_id      BIGINT         NOT NULL REFERENCES locations (id),
    product_id       BIGINT         NOT NULL REFERENCES products (id),
    quantity_gallons DECIMAL(14, 2) NOT NULL DEFAULT 0,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_inventory_location_product UNIQUE (location_id, product_id)
);

-- Fuel allocated from inventory onto a vehicle for a shift
CREATE TABLE allocations (
    id                 BIGSERIAL      PRIMARY KEY,
    shift_id           BIGINT         NOT NULL REFERENCES shifts (id),
    inventory_id       BIGINT         NOT NULL REFERENCES inventory (id),
    allocated_quantity DECIMAL(14, 2) NOT NULL,
    status             VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Migrate orders: replace free-text destination + driver/vehicle FKs
-- with shift FK (carries driver + vehicle) + location FK (destination)
ALTER TABLE orders
    ADD COLUMN shift_id    BIGINT REFERENCES shifts (id),
    ADD COLUMN location_id BIGINT REFERENCES locations (id),
    DROP COLUMN driver_id,
    DROP COLUMN vehicle_id,
    DROP COLUMN destination_name,
    DROP COLUMN destination_type;

-- Migrate order_items: replace free-text product name with product FK
ALTER TABLE order_items
    ADD COLUMN product_id BIGINT REFERENCES products (id),
    DROP COLUMN product_name;

-- GPS location pings from vehicles during active shifts
CREATE TABLE gps_locations (
    id          BIGSERIAL     PRIMARY KEY,
    vehicle_id  BIGINT        NOT NULL REFERENCES vehicles (id),
    shift_id    BIGINT        REFERENCES shifts (id),
    latitude    DECIMAL(9, 6) NOT NULL,
    longitude   DECIMAL(9, 6) NOT NULL,
    recorded_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Indices
CREATE INDEX idx_shifts_driver     ON shifts (driver_id);
CREATE INDEX idx_shifts_vehicle    ON shifts (vehicle_id);
CREATE INDEX idx_shifts_date       ON shifts (shift_date);
CREATE INDEX idx_shifts_status     ON shifts (status);
CREATE INDEX idx_inventory_loc     ON inventory (location_id);
CREATE INDEX idx_inventory_prod    ON inventory (product_id);
CREATE INDEX idx_allocs_shift      ON allocations (shift_id);
CREATE INDEX idx_orders_shift      ON orders (shift_id);
CREATE INDEX idx_orders_location   ON orders (location_id);
CREATE INDEX idx_orders_status     ON orders (status);

-- Used for fleet status: latest ping per vehicle
CREATE INDEX idx_gps_vehicle_time ON gps_locations (vehicle_id, recorded_at DESC);
CREATE INDEX idx_gps_shift        ON gps_locations (shift_id);
