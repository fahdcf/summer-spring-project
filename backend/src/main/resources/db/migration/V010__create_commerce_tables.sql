-- =============================================================================
-- V010__create_commerce_tables.sql
-- B2B VISTA — US-21 (E06 Panier & Checkout, ADR-005)
-- Create commerce domain tables:
--   carts, cart_items, order_groups, orders, order_lines,
--   product_snapshots, user_snapshots, order_event_logs
-- =============================================================================

-- =============================================================================
-- CARTS
-- A cart belongs to a single buyer user (within an establishment organization).
-- Carts are owned by a user; deleting the referenced user/organization is
-- restricted to preserve auditability of abandoned carts.
-- =============================================================================

CREATE TABLE carts
(
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id          UUID NOT NULL,
    organization_id        UUID NOT NULL,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_carts_owner_user
        FOREIGN KEY (owner_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_carts_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations(id)
        ON DELETE RESTRICT
);

COMMENT ON TABLE carts IS 'Shopping carts owned by a buyer user';
COMMENT ON COLUMN carts.owner_user_id IS 'Application user (Clerk-linked) who owns the cart';

-- =============================================================================
-- CART_ITEMS
-- Child of carts with CASCADE delete: removing a cart removes its lines.
-- A product may appear at most once per cart (flattened quantity model).
-- =============================================================================

CREATE TABLE cart_items
(
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cart_id     UUID NOT NULL,
    product_id  UUID NOT NULL,
    quantity    INTEGER NOT NULL,
    unit_price  NUMERIC(12, 2) NOT NULL,
    currency    VARCHAR(3) NOT NULL DEFAULT 'MAD',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_cart_items_cart_product
        UNIQUE (cart_id, product_id),

    CONSTRAINT fk_cart_items_cart
        FOREIGN KEY (cart_id)
        REFERENCES carts(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_cart_items_product
        FOREIGN KEY (product_id)
        REFERENCES products(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_cart_items_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_cart_items_unit_price
        CHECK (unit_price >= 0),

    CONSTRAINT chk_cart_items_currency
        CHECK (currency IN ('MAD', 'EUR', 'USD'))
);

COMMENT ON TABLE cart_items IS 'Line items within a cart';
COMMENT ON COLUMN cart_items.unit_price IS 'Price captured at the moment the item was added';

-- =============================================================================
-- ORDER_GROUPS
-- A purchase event initiated by a buyer; may span multiple suppliers and is
-- therefore split into multiple orders (one per supplier).
-- =============================================================================

CREATE TABLE order_groups
(
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    buyer_user_id          UUID NOT NULL,
    buyer_organization_id  UUID NOT NULL,
    total_amount           NUMERIC(14, 2),
    currency               VARCHAR(3) NOT NULL DEFAULT 'MAD',
    placed_at              TIMESTAMPTZ,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_order_groups_buyer_user
        FOREIGN KEY (buyer_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_order_groups_buyer_organization
        FOREIGN KEY (buyer_organization_id)
        REFERENCES organizations(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_order_groups_total_amount
        CHECK (total_amount IS NULL OR total_amount >= 0),

    CONSTRAINT chk_order_groups_currency
        CHECK (currency IN ('MAD', 'EUR', 'USD'))
);

COMMENT ON TABLE order_groups IS 'A buyer-initiated purchase spanning one or more supplier orders';

-- =============================================================================
-- PRODUCT_SNAPSHOTS
-- INSERT-only immutable copy of a product at the time of sale.
-- No soft-delete columns are present by design (ADR-005 traceability).
-- =============================================================================

CREATE TABLE product_snapshots
(
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_product_id UUID NOT NULL,
    organization_id  UUID NOT NULL,
    name             VARCHAR(255),
    slug             VARCHAR(255),
    sku              VARCHAR(255),
    base_price       NUMERIC(12, 2),
    currency         VARCHAR(3),
    unit             VARCHAR(20),
    publication_status VARCHAR(20),
    image_url        VARCHAR(500),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_product_snapshots_source_product
        FOREIGN KEY (source_product_id)
        REFERENCES products(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_product_snapshots_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_product_snapshots_unit
        CHECK (unit IS NULL OR unit IN (
            'KG', 'G', 'L', 'ML', 'PIECE', 'BOX', 'PACK', 'BOTTLE', 'BAG'
        )),

    CONSTRAINT chk_product_snapshots_publication_status
        CHECK (publication_status IS NULL OR publication_status IN (
            'DRAFT', 'PUBLISHED', 'UNPUBLISHED'
        )),

    CONSTRAINT chk_product_snapshots_currency
        CHECK (currency IS NULL OR currency IN ('MAD', 'EUR', 'USD'))
);

COMMENT ON TABLE product_snapshots IS 'Immutable, INSERT-only copy of a product at sale time';
COMMENT ON COLUMN product_snapshots.source_product_id IS 'Live product this snapshot was flattened from';

-- =============================================================================
-- USER_SNAPSHOTS
-- INSERT-only immutable copy of a buyer/supplier user identity at the time of
-- the order event. No soft-delete columns (ADR-005 traceability).
-- =============================================================================

CREATE TABLE user_snapshots
(
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_user_id   UUID NOT NULL,
    organization_id  UUID NOT NULL,
    clerk_user_id    VARCHAR(255),
    role             VARCHAR(20),
    email            VARCHAR(255),
    display_name     VARCHAR(255),
    preferred_locale VARCHAR(10),
    status           VARCHAR(20),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_user_snapshots_source_user
        FOREIGN KEY (source_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_user_snapshots_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_user_snapshots_role
        CHECK (role IS NULL OR role IN (
            'OWNER', 'MANAGER', 'STAFF', 'SUPERADMIN'
        )),

    CONSTRAINT chk_user_snapshots_preferred_locale
        CHECK (preferred_locale IS NULL OR preferred_locale IN ('fr', 'ar', 'en')),

    CONSTRAINT chk_user_snapshots_status
        CHECK (status IS NULL OR status IN ('ACTIVE', 'SUSPENDED'))
);

COMMENT ON TABLE user_snapshots IS 'Immutable, INSERT-only copy of a user identity at event time';
COMMENT ON COLUMN user_snapshots.source_user_id IS 'Live user this snapshot was flattened from';

-- =============================================================================
-- ORDERS
-- One order per supplier within an order group. Traceable: deleting the parent
-- order group, supplier, or referencing snapshot is restricted.
-- =============================================================================

CREATE TABLE orders
(
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_group_id           UUID NOT NULL,
    supplier_organization_id UUID NOT NULL,
    status                   VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    commission_status        VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    commission_amount        NUMERIC(12, 2),
    subtotal                 NUMERIC(14, 2),
    currency                 VARCHAR(3) NOT NULL DEFAULT 'MAD',
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_orders_order_group
        FOREIGN KEY (order_group_id)
        REFERENCES order_groups(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_orders_supplier_organization
        FOREIGN KEY (supplier_organization_id)
        REFERENCES organizations(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_orders_status
        CHECK (status IN (
            'PENDING', 'CONFIRMED', 'IN_PREPARATION',
            'SHIPPED', 'DELIVERED', 'COMPLETED', 'CANCELLED'
        )),

    CONSTRAINT chk_orders_commission_status
        CHECK (commission_status IN (
            'PENDING', 'CALCULATED', 'DUE', 'PAID', 'WAIVED', 'FAILED'
        )),

    CONSTRAINT chk_orders_commission_amount
        CHECK (commission_amount IS NULL OR commission_amount >= 0),

    CONSTRAINT chk_orders_subtotal
        CHECK (subtotal IS NULL OR subtotal >= 0),

    CONSTRAINT chk_orders_currency
        CHECK (currency IN ('MAD', 'EUR', 'USD'))
);

COMMENT ON TABLE orders IS 'A single-supplier order, child of an order group';

-- =============================================================================
-- ORDER_LINES
-- Child of orders. Deleting an order while lines still reference it is
-- restricted (orders are a traceable entity per ADR-005). Each line references
-- an immutable product snapshot.
-- =============================================================================

CREATE TABLE order_lines
(
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id             UUID NOT NULL,
    product_snapshot_id  UUID NOT NULL,
    quantity             INTEGER NOT NULL,
    unit_price           NUMERIC(12, 2) NOT NULL,
    line_total           NUMERIC(14, 2) NOT NULL,
    currency             VARCHAR(3) NOT NULL DEFAULT 'MAD',
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_order_lines_order
        FOREIGN KEY (order_id)
        REFERENCES orders(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_order_lines_product_snapshot
        FOREIGN KEY (product_snapshot_id)
        REFERENCES product_snapshots(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_order_lines_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_order_lines_unit_price
        CHECK (unit_price >= 0),

    CONSTRAINT chk_order_lines_line_total
        CHECK (line_total >= 0),

    CONSTRAINT chk_order_lines_currency
        CHECK (currency IN ('MAD', 'EUR', 'USD'))
);

COMMENT ON TABLE order_lines IS 'Line items within an order, each bound to a product snapshot';

-- =============================================================================
-- ORDER_EVENT_LOGS
-- Append-only audit trail of order lifecycle events. Traceable: deleting the
-- referenced order or actor snapshot is restricted.
-- =============================================================================

CREATE TABLE order_event_logs
(
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id               UUID NOT NULL,
    actor_type             VARCHAR(20) NOT NULL,
    actor_user_snapshot_id UUID,
    event_type             VARCHAR(50) NOT NULL,
    message                TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_order_event_logs_order
        FOREIGN KEY (order_id)
        REFERENCES orders(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_order_event_logs_actor_user_snapshot
        FOREIGN KEY (actor_user_snapshot_id)
        REFERENCES user_snapshots(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_order_event_logs_actor_type
        CHECK (actor_type IN (
            'SYSTEM', 'BUYER', 'SUPPLIER', 'ADMIN', 'WEBHOOK'
        ))
);

COMMENT ON TABLE order_event_logs IS 'Append-only audit log of order lifecycle events';

-- =============================================================================
-- INDEXES
-- =============================================================================

CREATE INDEX idx_carts_owner_user ON carts (owner_user_id);
CREATE INDEX idx_carts_organization ON carts (organization_id);

CREATE INDEX idx_cart_items_cart ON cart_items (cart_id);
CREATE INDEX idx_cart_items_product ON cart_items (product_id);

CREATE INDEX idx_order_groups_buyer_user ON order_groups (buyer_user_id);
CREATE INDEX idx_order_groups_buyer_organization ON order_groups (buyer_organization_id);

CREATE INDEX idx_product_snapshots_source_product ON product_snapshots (source_product_id);
CREATE INDEX idx_product_snapshots_organization ON product_snapshots (organization_id);

CREATE INDEX idx_user_snapshots_source_user ON user_snapshots (source_user_id);
CREATE INDEX idx_user_snapshots_organization ON user_snapshots (organization_id);

CREATE INDEX idx_orders_order_group ON orders (order_group_id);
CREATE INDEX idx_orders_supplier_organization ON orders (supplier_organization_id);
CREATE INDEX idx_orders_status ON orders (status);

CREATE INDEX idx_order_lines_order ON order_lines (order_id);
CREATE INDEX idx_order_lines_product_snapshot ON order_lines (product_snapshot_id);

CREATE INDEX idx_order_event_logs_order ON order_event_logs (order_id);
CREATE INDEX idx_order_event_logs_actor_snapshot ON order_event_logs (actor_user_snapshot_id);