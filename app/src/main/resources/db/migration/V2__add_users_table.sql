CREATE TABLE users (
    id            BIGSERIAL    PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'DRIVER',
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL
);

ALTER TABLE drivers
    ADD COLUMN user_id BIGINT REFERENCES users (id),
    DROP COLUMN email;

CREATE INDEX idx_users_email   ON users (email);
CREATE INDEX idx_drivers_user  ON drivers (user_id);
