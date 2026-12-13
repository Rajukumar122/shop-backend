CREATE SCHEMA IF NOT EXISTS bms;

CREATE TABLE IF NOT EXISTS bms.t_order (
    order_id BIGSERIAL PRIMARY KEY,
    cart_id BIGINT,
    user_id BIGINT,
    paymant_mode VARCHAR(10),
    cash NUMERIC(19, 2),
    online NUMERIC(19, 2),
    idempotency_key VARCHAR(120),
    status VARCHAR(30) NOT NULL DEFAULT 'CONFIRMED',
    cancelled_at TIMESTAMP,
    cancelled_by VARCHAR(100),
    cancel_reason VARCHAR(255),
    stock_deducted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100)
);

ALTER TABLE bms.t_order
    ADD COLUMN IF NOT EXISTS status VARCHAR(30) NOT NULL DEFAULT 'CONFIRMED',
    ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS cancelled_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS cancel_reason VARCHAR(255),
    ADD COLUMN IF NOT EXISTS stock_deducted BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS ux_order_idempotency_key
    ON bms.t_order (idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE TABLE IF NOT EXISTS bms.t_order_return (
    return_id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL,
    idempotency_key VARCHAR(120),
    reason VARCHAR(255),
    created_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_order_return_idemp
    ON bms.t_order_return (idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_order_return_order_id
    ON bms.t_order_return (order_id);

CREATE TABLE IF NOT EXISTS bms.t_order_return_item (
    return_item_id BIGSERIAL PRIMARY KEY,
    return_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    sku VARCHAR(120) NOT NULL,
    quantity INTEGER NOT NULL,
    restockable BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_order_return_item_order_sku
    ON bms.t_order_return_item (order_id, sku);
