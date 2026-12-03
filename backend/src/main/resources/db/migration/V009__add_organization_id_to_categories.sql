-- =============================================================================
-- V009__add_organization_id_to_categories.sql
-- B2B VISTA
-- Add organization_id column to categories table for tenant-specific categories
-- =============================================================================

ALTER TABLE categories
    ADD COLUMN organization_id UUID;

ALTER TABLE categories
    ADD CONSTRAINT fk_categories_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations(id)
        ON DELETE RESTRICT;

CREATE INDEX idx_categories_organization
ON categories (organization_id);