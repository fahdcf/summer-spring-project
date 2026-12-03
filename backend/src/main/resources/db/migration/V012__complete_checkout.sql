ALTER TABLE order_groups ADD COLUMN checkout_key UUID;
ALTER TABLE order_groups ADD CONSTRAINT uq_order_group_checkout
    UNIQUE (buyer_organization_id, buyer_user_id, checkout_key);

ALTER TABLE orders ADD COLUMN order_number VARCHAR(44);
UPDATE orders SET order_number = 'BV-' || UPPER(CAST(id AS VARCHAR));
ALTER TABLE orders ALTER COLUMN order_number SET NOT NULL;
ALTER TABLE orders ALTER COLUMN order_number SET DEFAULT ('BV-' || UPPER(CAST(gen_random_uuid() AS VARCHAR)));
ALTER TABLE orders ADD CONSTRAINT uq_orders_order_number UNIQUE (order_number);
ALTER TABLE orders ADD COLUMN delivery_address TEXT;
ALTER TABLE orders ADD COLUMN notes TEXT;
ALTER TABLE orders ADD COLUMN commission_rate NUMERIC(7, 6);
ALTER TABLE orders ADD CONSTRAINT chk_orders_commission_rate
    CHECK (commission_rate BETWEEN 0 AND 1);

ALTER TABLE orders DROP CONSTRAINT chk_orders_commission_status;
ALTER TABLE orders ADD CONSTRAINT chk_orders_commission_status
    CHECK (commission_status IN ('PENDING', 'CALCULATED', 'DUE', 'PAID', 'WAIVED',
        'FAILED', 'EARNED', 'CANCELLED'));

CREATE INDEX idx_orders_supplier_created ON orders (supplier_organization_id, created_at DESC);
