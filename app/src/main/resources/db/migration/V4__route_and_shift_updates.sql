-- Add GPS coordinates to locations (hubs and terminals)
ALTER TABLE locations
    ADD COLUMN latitude  DECIMAL(9, 6),
    ADD COLUMN longitude DECIMAL(9, 6);

-- Shift time window (8-hour blocks) + nullable vehicle (allocated separately)
ALTER TABLE shifts
    ADD COLUMN start_time TIME NOT NULL DEFAULT '08:00:00',
    ADD COLUMN end_time   TIME NOT NULL DEFAULT '16:00:00';

ALTER TABLE shifts
    ALTER COLUMN vehicle_id DROP NOT NULL;

-- Driver assignments: which drivers are assigned to a source or hub location
CREATE TABLE driver_assignments (
    id          BIGSERIAL PRIMARY KEY,
    location_id BIGINT NOT NULL REFERENCES locations (id),
    driver_id   BIGINT NOT NULL REFERENCES drivers (id),
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_driver_assignment UNIQUE (location_id, driver_id)
);

-- Route: Source → Hub → Terminal (three fixed points)
-- distance_km   = straight-line Source → Terminal
-- multi_day     = true when distance_km > 500 (journey split across two days via hub)
CREATE TABLE routes (
    id           BIGSERIAL     PRIMARY KEY,
    name         VARCHAR(255)  NOT NULL,
    source_id    BIGINT        NOT NULL REFERENCES locations (id),
    hub_id       BIGINT        NOT NULL REFERENCES locations (id),
    terminal_id  BIGINT        NOT NULL REFERENCES locations (id),
    distance_km  DECIMAL(10, 2),
    multi_day    BOOLEAN       NOT NULL DEFAULT FALSE,
    status       VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_driver_assign_loc    ON driver_assignments (location_id);
CREATE INDEX idx_driver_assign_driver ON driver_assignments (driver_id);
CREATE INDEX idx_routes_source     ON routes (source_id);
CREATE INDEX idx_routes_terminal   ON routes (terminal_id);
