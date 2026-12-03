-- =============================================================================
-- V007__add_product_unit.sql
-- B2B VISTA
-- Add persisted unit to products
-- =============================================================================

ALTER TABLE products
    ADD COLUMN unit VARCHAR(20);

UPDATE products
SET unit = 'PIECE'
WHERE unit IS NULL;

ALTER TABLE products
    ALTER COLUMN unit SET NOT NULL;

ALTER TABLE products
    ADD CONSTRAINT chk_products_unit
        CHECK (
            unit IN (
                'KG',
                'G',
                'L',
                'ML',
                'PIECE',
                'BOX',
                'PACK',
                'BOTTLE',
                'BAG'
            )
        );
