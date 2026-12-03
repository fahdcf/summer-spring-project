-- =============================================================================
-- V001__create_auth_tables.sql
-- B2B VISTA
-- Create authentication tables
-- =============================================================================

-- =============================================================================
-- ORGANIZATIONS
-- =============================================================================

CREATE TABLE organizations
(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    type VARCHAR(20) NOT NULL,

    name VARCHAR(255) NOT NULL,

    slug VARCHAR(255) NOT NULL,

    logo_url VARCHAR(500),

    address TEXT,

    phone VARCHAR(50),

    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_organizations_slug
        UNIQUE (slug),

    CONSTRAINT chk_organizations_type
        CHECK (
            type IN (
                'SUPPLIER',
                'ESTABLISHMENT'
            )
        ),

    CONSTRAINT chk_organizations_status
        CHECK (
            status IN (
                'ACTIVE',
                'SUSPENDED'
            )
        )
);

COMMENT ON TABLE organizations IS
'Organizations (Suppliers and Establishments)';

COMMENT ON COLUMN organizations.is_deleted IS
'Soft delete flag';

-- =============================================================================
-- USERS
-- =============================================================================

CREATE TABLE users
(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    clerk_user_id VARCHAR(255) NOT NULL,

    organization_id UUID NOT NULL,

    role VARCHAR(20) NOT NULL,

    preferred_locale VARCHAR(5) NOT NULL DEFAULT 'fr',

    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_users_clerk_user_id
        UNIQUE (clerk_user_id),

    CONSTRAINT fk_users_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_users_role
        CHECK (
            role IN (
                'OWNER',
                'MANAGER',
                'STAFF',
                'SUPERADMIN'
            )
        ),

    CONSTRAINT chk_users_locale
        CHECK (
            preferred_locale IN (
                'fr',
                'ar',
                'en'
            )
        ),

    CONSTRAINT chk_users_status
        CHECK (
            status IN (
                'ACTIVE',
                'SUSPENDED'
            )
        )
);

COMMENT ON TABLE users IS
'Application users linked to Clerk';

COMMENT ON COLUMN users.clerk_user_id IS
'Unique identifier returned by Clerk';

COMMENT ON COLUMN users.role IS
'Application role';

-- =============================================================================
-- INDEXES
-- =============================================================================

CREATE INDEX idx_organizations_active
ON organizations (id)
WHERE is_deleted = FALSE;

CREATE INDEX idx_organizations_type
ON organizations (type);

CREATE INDEX idx_organizations_status
ON organizations (status);

CREATE INDEX idx_users_organization
ON users (organization_id);

CREATE INDEX idx_users_role
ON users (role);

CREATE INDEX idx_users_status
ON users (status);

CREATE INDEX idx_users_active
ON users (organization_id)
WHERE is_deleted = FALSE;
