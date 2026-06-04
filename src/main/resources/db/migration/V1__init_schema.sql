
CREATE TABLE drivers (
    id             BIGSERIAL    PRIMARY KEY,
    name           VARCHAR(255) NOT NULL,
    license_number VARCHAR(100) NOT NULL UNIQUE,
    phone          VARCHAR(20),
    email          VARCHAR(255),
    status         VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE vehicles (
    id           BIGSERIAL    PRIMARY KEY,
    plate_number VARCHAR(50)  NOT NULL UNIQUE,
    model        VARCHAR(255),
    capacity     DECIMAL(12, 2),
    status       VARCHAR(20)  NOT NULL DEFAULT 'AVAILABLE',
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE orders (
    id               BIGSERIAL    PRIMARY KEY,
    driver_id        BIGINT       NOT NULL REFERENCES drivers (id),
    vehicle_id       BIGINT       NOT NULL REFERENCES vehicles (id),
    destination_name VARCHAR(255) NOT NULL,
    destination_type VARCHAR(20)  NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    failure_reason   VARCHAR(500),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE order_items (
    id                 BIGSERIAL      PRIMARY KEY,
    order_id           BIGINT         NOT NULL REFERENCES orders (id),
    product_name       VARCHAR(100)   NOT NULL,
    assigned_quantity  DECIMAL(14, 2) NOT NULL,
    delivered_quantity DECIMAL(14, 2),
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_orders_driver    ON orders (driver_id);
CREATE INDEX idx_orders_vehicle   ON orders (vehicle_id);
CREATE INDEX idx_orders_status    ON orders (status);
CREATE INDEX idx_order_items_order ON order_items (order_id);
