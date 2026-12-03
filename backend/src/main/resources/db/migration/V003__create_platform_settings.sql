-- =============================================================================
-- V002__create_platform_settings.sql
-- B2B VISTA
-- Create platform settings and seed initial SUPERADMIN account
-- =============================================================================

-- =============================================================================
-- PLATFORM SETTINGS
-- =============================================================================

CREATE TABLE IF NOT EXISTS platform_settings
(
    key VARCHAR(100) PRIMARY KEY,

    value TEXT NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_by UUID,

    CONSTRAINT fk_platform_settings_updated_by
        FOREIGN KEY (updated_by)
        REFERENCES users(id)
        ON DELETE RESTRICT
);

COMMENT ON TABLE platform_settings IS
'Platform-level configuration settings';

COMMENT ON COLUMN platform_settings.key IS
'Unique platform setting key';

COMMENT ON COLUMN platform_settings.value IS
'Platform setting value';

-- =============================================================================
-- DEFAULT SETTINGS
-- =============================================================================

INSERT INTO platform_settings (
    key,
    value
)
VALUES (
    'commission_rate',
    '0.05'
)
ON CONFLICT (key)
DO UPDATE SET
    value = EXCLUDED.value,
    updated_at = NOW();

-- =============================================================================
-- INITIAL SUPERADMIN SEED
-- =============================================================================

INSERT INTO organizations (
    type,
    name,
    slug,
    status
)
VALUES (
    'SUPPLIER',
    'B2B Vista Platform',
    'b2b-vista-platform',
    'ACTIVE'
)
ON CONFLICT (slug)
DO UPDATE SET
    name = EXCLUDED.name,
    status = EXCLUDED.status,
    is_deleted = FALSE,
    updated_at = NOW();

INSERT INTO users (
    clerk_user_id,
    organization_id,
    role,
    preferred_locale,
    status
)
SELECT
    'seed_superadmin_replace_with_real_clerk_user_id',
    organizations.id,
    'SUPERADMIN',
    'fr',
    'ACTIVE'
FROM organizations
WHERE organizations.slug = 'b2b-vista-platform'
ON CONFLICT (clerk_user_id)
DO UPDATE SET
    organization_id = EXCLUDED.organization_id,
    role = EXCLUDED.role,
    status = EXCLUDED.status,
    is_deleted = FALSE,
    updated_at = NOW();
