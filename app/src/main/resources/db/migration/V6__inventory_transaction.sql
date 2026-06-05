CREATE TABLE inventory_transaction (
    id          BIGSERIAL PRIMARY KEY,
    inventory_id BIGINT NOT NULL REFERENCES inventory(id),
    type        VARCHAR(20) NOT NULL,
    quantity    NUMERIC(12, 3) NOT NULL,
    tx_date     DATE NOT NULL,
    note        VARCHAR(255),
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_inv_tx_inventory_id ON inventory_transaction(inventory_id);
CREATE INDEX idx_inv_tx_date ON inventory_transaction(tx_date);
