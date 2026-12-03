-- =============================================================================
-- V005__create_catalogue_tables.sql
-- B2B VISTA
-- Create catalogue tables: categories, products, product_localizations,
-- product_categories
-- =============================================================================

-- =============================================================================
-- CATEGORIES
-- =============================================================================

CREATE TABLE categories
(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    parent_id UUID,

    name_fr VARCHAR(255) NOT NULL,

    name_ar VARCHAR(255) NOT NULL,

    name_en VARCHAR(255) NOT NULL,

    slug VARCHAR(255) NOT NULL,

    description_fr TEXT,

    description_ar TEXT,

    description_en TEXT,

    sort_order INTEGER NOT NULL DEFAULT 0,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_categories_slug
        UNIQUE (slug),

    CONSTRAINT fk_categories_parent
        FOREIGN KEY (parent_id)
        REFERENCES categories(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_categories_sort_order
        CHECK (sort_order >= 0)
);

COMMENT ON TABLE categories IS
'Product categories with multilingual support and hierarchical structure';

COMMENT ON COLUMN categories.parent_id IS
'Self-referencing FK for category hierarchy';

COMMENT ON COLUMN categories.is_deleted IS
'Soft delete flag';

-- =============================================================================
-- PRODUCTS
-- =============================================================================

CREATE TABLE products
(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    organization_id UUID NOT NULL,

    name VARCHAR(255) NOT NULL,

    slug VARCHAR(255) NOT NULL,

    sku VARCHAR(100),

    base_price DECIMAL(10, 2),

    currency VARCHAR(3) DEFAULT 'MAD',

    publication_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_products_slug
        UNIQUE (slug),

    CONSTRAINT fk_products_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_products_publication_status
        CHECK (
            publication_status IN (
                'DRAFT',
                'PUBLISHED',
                'UNPUBLISHED'
            )
        ),

    CONSTRAINT chk_products_base_price
        CHECK (base_price IS NULL OR base_price >= 0)
);

COMMENT ON TABLE products IS
'Products offered by suppliers in the B2B catalogue';

COMMENT ON COLUMN products.publication_status IS
'Publication workflow status';

COMMENT ON COLUMN products.is_deleted IS
'Soft delete flag';

-- =============================================================================
-- PRODUCT LOCALIZATIONS
-- =============================================================================

CREATE TABLE product_localizations
(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    product_id UUID NOT NULL,

    language VARCHAR(5) NOT NULL,

    name VARCHAR(255) NOT NULL,

    description TEXT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_product_localizations_product_language
        UNIQUE (product_id, language),

    CONSTRAINT fk_product_localizations_product
        FOREIGN KEY (product_id)
        REFERENCES products(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_product_localizations_language
        CHECK (
            language IN (
                'fr',
                'ar',
                'en'
            )
        )
);

COMMENT ON TABLE product_localizations IS
'Localized name and description for each product';

COMMENT ON COLUMN product_localizations.language IS
'ISO 639-1 language code (fr, ar, en)';

-- =============================================================================
-- PRODUCT CATEGORIES (junction)
-- =============================================================================

CREATE TABLE product_categories
(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    product_id UUID NOT NULL,

    category_id UUID NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_product_categories_product_category
        UNIQUE (product_id, category_id),

    CONSTRAINT fk_product_categories_product
        FOREIGN KEY (product_id)
        REFERENCES products(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_product_categories_category
        FOREIGN KEY (category_id)
        REFERENCES categories(id)
        ON DELETE RESTRICT
);

COMMENT ON TABLE product_categories IS
'Junction table linking products to categories';

-- =============================================================================
-- INDEXES
-- =============================================================================

-- Categories
CREATE INDEX idx_categories_active
ON categories (id)
WHERE is_deleted = FALSE;

CREATE INDEX idx_categories_parent
ON categories (parent_id);

CREATE INDEX idx_categories_sort_order
ON categories (sort_order);

-- Products
CREATE INDEX idx_products_publication_status
ON products (publication_status);

CREATE INDEX idx_products_active
ON products (id)
WHERE is_deleted = FALSE;

CREATE INDEX idx_products_organization
ON products (organization_id);

-- Product localizations
CREATE INDEX idx_product_localizations_product
ON product_localizations (product_id);

-- Product categories
CREATE INDEX idx_product_categories_product
ON product_categories (product_id);

CREATE INDEX idx_product_categories_category
ON product_categories (category_id);
