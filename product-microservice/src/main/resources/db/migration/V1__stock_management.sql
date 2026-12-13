CREATE SCHEMA IF NOT EXISTS pms;

CREATE TABLE IF NOT EXISTS pms.t_stock (
    stock_id BIGSERIAL PRIMARY KEY,
    variant_id BIGINT,
    item_id BIGINT,
    sku VARCHAR(120),
    quantity INTEGER NOT NULL DEFAULT 0,
    reorder_threshold INTEGER NOT NULL DEFAULT 5,
    warehouse_id BIGINT,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100)
);

ALTER TABLE pms.t_stock
    ALTER COLUMN variant_id DROP NOT NULL;

ALTER TABLE pms.t_stock
    ADD COLUMN IF NOT EXISTS item_id BIGINT,
    ADD COLUMN IF NOT EXISTS sku VARCHAR(120),
    ADD COLUMN IF NOT EXISTS reorder_threshold INTEGER NOT NULL DEFAULT 5,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

CREATE UNIQUE INDEX IF NOT EXISTS ux_stock_item_id
    ON pms.t_stock (item_id)
    WHERE item_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_stock_sku
    ON pms.t_stock (sku);

CREATE INDEX IF NOT EXISTS idx_stock_qty_threshold
    ON pms.t_stock (quantity, reorder_threshold);

CREATE INDEX IF NOT EXISTS idx_stock_variant_id
    ON pms.t_stock (variant_id);

-- Backfill initial stock rows for existing items without overwriting existing t_stock records
DO $$
BEGIN
    IF to_regclass('pms.t_item') IS NOT NULL THEN
        INSERT INTO pms.t_stock (
            variant_id, item_id, sku, quantity, reorder_threshold, version,
            created_at, updated_at, created_by, updated_by
        )
        SELECT
            i.variant_id, i.item_id, i.sku, 0, 5, 0,
            COALESCE(i.created_at, NOW()), NOW(), 'MIGRATION', 'MIGRATION'
        FROM pms.t_item i
        WHERE NOT EXISTS (
            SELECT 1 FROM pms.t_stock s WHERE s.item_id = i.item_id
        );
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS pms.t_stock_movement (
    movement_id BIGSERIAL PRIMARY KEY,
    stock_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    sku VARCHAR(120) NOT NULL,
    movement_type VARCHAR(40) NOT NULL,
    quantity_delta INTEGER NOT NULL,
    quantity_before INTEGER NOT NULL,
    quantity_after INTEGER NOT NULL,
    reference_type VARCHAR(40),
    reference_id VARCHAR(100),
    idempotency_key VARCHAR(120),
    reason VARCHAR(255),
    created_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_stock_movement_idemp_sku
    ON pms.t_stock_movement (idempotency_key, sku, movement_type)
    WHERE idempotency_key IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_stock_movement_sku_created
    ON pms.t_stock_movement (sku, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_stock_movement_ref
    ON pms.t_stock_movement (reference_type, reference_id);
