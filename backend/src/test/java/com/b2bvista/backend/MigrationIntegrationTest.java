package com.b2bvista.backend;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@ActiveProfiles("test")
@SpringBootTest
@Testcontainers
class MigrationIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoadsAndFlywayMigrates() {
        // If we reach here, Spring started and Flyway V001 & V002 executed successfully against the container.
        assertTrue(postgres.isRunning());
    }

    @Test
    void testRoleCheckConstraint() {
        // Testing the CHECK constraint on role column from V001
        Exception exception = assertThrows(Exception.class, () -> {
            // Insert with invalid role outside of allowed set (OWNER, MANAGER, STAFF, SUPERADMIN)
            // Also include organization_id since it's NOT NULL
            jdbcTemplate.execute(
                "INSERT INTO organizations (id, type, name, slug, status) " +
                "VALUES (gen_random_uuid(), 'SUPPLIER', 'TestOrg', 'test_slug', 'ACTIVE')"
            );

            jdbcTemplate.execute(
                "INSERT INTO users (id, clerk_user_id, organization_id, role) " +
                "VALUES (gen_random_uuid(), 'test_clerk_id', " +
                "(SELECT id FROM organizations WHERE slug = 'test_slug'), 'HACKER')"
            );
        });

        // Assert that the database explicitly rejected it due to the chk_users_role constraint
        assertTrue(
            exception.getMessage().toLowerCase().contains("violates check constraint")
            || exception.getMessage().toLowerCase().contains("chk_users_role")
        );
    }

    // =========================================================================
    // V003 — Catalogue tables tests
    // =========================================================================

    private UUID insertTestOrganization() {
        jdbcTemplate.execute(
            "INSERT INTO organizations (id, type, name, slug, status) " +
            "VALUES (gen_random_uuid(), 'SUPPLIER', 'TestSupplier', 'test_supplier_" + UUID.randomUUID() + "', 'ACTIVE')"
        );
        return jdbcTemplate.queryForObject(
            "SELECT id FROM organizations WHERE slug LIKE 'test_supplier_%' ORDER BY created_at DESC LIMIT 1",
            UUID.class
        );
    }

    @Test
    void catalogueTablesExist() {
        Long categories = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'categories'", Long.class);
        Long products = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'products'", Long.class);
        Long localizations = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'product_localizations'", Long.class);
        Long junction = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'product_categories'", Long.class);

        assertEquals(1L, categories);
        assertEquals(1L, products);
        assertEquals(1L, localizations);
        assertEquals(1L, junction);
    }

    @Test
    void duplicateProductLocalizationRejected() {
        UUID orgId = insertTestOrganization();

        jdbcTemplate.execute(
            "INSERT INTO products (id, organization_id, name, slug, publication_status, unit) " +
            "VALUES (gen_random_uuid(), '" + orgId + "', 'Dup Prod', 'dup_prod_" + UUID.randomUUID() + "', 'DRAFT', 'PIECE')"
        );
        UUID productId = jdbcTemplate.queryForObject(
            "SELECT id FROM products ORDER BY created_at DESC LIMIT 1", UUID.class);

        jdbcTemplate.execute(
            "INSERT INTO product_localizations (product_id, language, name) " +
            "VALUES ('" + productId + "', 'fr', 'Nom FR')"
        );

        Exception ex = assertThrows(Exception.class, () ->
            jdbcTemplate.execute(
                "INSERT INTO product_localizations (product_id, language, name) " +
                "VALUES ('" + productId + "', 'fr', 'Nom FR 2')"
            )
        );

        assertTrue(
            ex.getMessage().contains("uq_product_localizations_product_language")
        );
    }

    @Test
    void duplicateProductCategoryRejected() {
        UUID orgId = insertTestOrganization();

        jdbcTemplate.execute(
            "INSERT INTO categories (name_fr, name_ar, name_en, slug) " +
            "VALUES ('Cat Dup', 'فئة', 'Cat Dup', 'cat_dup_" + UUID.randomUUID() + "')"
        );
        UUID categoryId = jdbcTemplate.queryForObject(
            "SELECT id FROM categories ORDER BY created_at DESC LIMIT 1", UUID.class);

        jdbcTemplate.execute(
            "INSERT INTO products (id, organization_id, name, slug, publication_status, unit) " +
            "VALUES (gen_random_uuid(), '" + orgId + "', 'Dup Cat Prod', 'dup_cat_prod_" + UUID.randomUUID() + "', 'DRAFT', 'PIECE')"
        );
        UUID productId = jdbcTemplate.queryForObject(
            "SELECT id FROM products ORDER BY created_at DESC LIMIT 1", UUID.class);

        jdbcTemplate.execute(
            "INSERT INTO product_categories (product_id, category_id) VALUES ('" + productId + "', '" + categoryId + "')"
        );

        Exception ex = assertThrows(Exception.class, () ->
            jdbcTemplate.execute(
                "INSERT INTO product_categories (product_id, category_id) VALUES ('" + productId + "', '" + categoryId + "')"
            )
        );

        assertTrue(
            ex.getMessage().contains("uq_product_categories_product_category")
        );
    }

    @Test
    void invalidPublicationStatusRejected() {
        UUID orgId = insertTestOrganization();

        Exception ex = assertThrows(Exception.class, () ->
            jdbcTemplate.execute(
                "INSERT INTO products (organization_id, name, slug, publication_status, unit) " +
                "VALUES ('" + orgId + "', 'Bad Status', 'bad_status_" + UUID.randomUUID() + "', 'INVALID', 'PIECE')"
            )
        );

        assertTrue(
            ex.getMessage().contains("chk_products_publication_status")
        );
    }

    @Test
    void invalidLanguageRejected() {
        UUID orgId = insertTestOrganization();

        jdbcTemplate.execute(
            "INSERT INTO products (organization_id, name, slug, unit) " +
            "VALUES ('" + orgId + "', 'Lang Test', 'lang_test_" + UUID.randomUUID() + "', 'PIECE')"
        );
        UUID productId = jdbcTemplate.queryForObject(
            "SELECT id FROM products ORDER BY created_at DESC LIMIT 1", UUID.class);

        Exception ex = assertThrows(Exception.class, () ->
            jdbcTemplate.execute(
                "INSERT INTO product_localizations (product_id, language, name) " +
                "VALUES ('" + productId + "', 'de', 'Deutsch')"
            )
        );

        assertTrue(
            ex.getMessage().contains("chk_product_localizations_language")
        );
    }

    @Test
    void isDeletedDefaultsFalse() {
        UUID orgId = insertTestOrganization();

        jdbcTemplate.execute(
            "INSERT INTO categories (name_fr, name_ar, name_en, slug) " +
            "VALUES ('Del Cat', 'فئة', 'Del Cat', 'del_cat_" + UUID.randomUUID() + "')"
        );
        Boolean catDeleted = jdbcTemplate.queryForObject(
            "SELECT is_deleted FROM categories ORDER BY created_at DESC LIMIT 1", Boolean.class);
        assertEquals(false, catDeleted);

        jdbcTemplate.execute(
            "INSERT INTO products (organization_id, name, slug, unit) " +
            "VALUES ('" + orgId + "', 'Del Prod', 'del_prod_" + UUID.randomUUID() + "', 'PIECE')"
        );
        Boolean prodDeleted = jdbcTemplate.queryForObject(
            "SELECT is_deleted FROM products ORDER BY created_at DESC LIMIT 1", Boolean.class);
        assertEquals(false, prodDeleted);
    }

    @Test
    void deleteProductWithLocalizationRestricted() {
        UUID orgId = insertTestOrganization();

        jdbcTemplate.execute(
            "INSERT INTO products (id, organization_id, name, slug, unit) " +
            "VALUES (gen_random_uuid(), '" + orgId + "', 'RESTRICT Prod', 'restrict_prod_" + UUID.randomUUID() + "', 'PIECE')"
        );
        UUID productId = jdbcTemplate.queryForObject(
            "SELECT id FROM products ORDER BY created_at DESC LIMIT 1", UUID.class);

        jdbcTemplate.execute(
            "INSERT INTO product_localizations (product_id, language, name) " +
            "VALUES ('" + productId + "', 'fr', 'Nom')"
        );

        Exception ex = assertThrows(Exception.class, () ->
            jdbcTemplate.execute("DELETE FROM products WHERE id = '" + productId + "'")
        );

        assertTrue(
            ex.getMessage().contains("fk_product_localizations_product")
        );
    }

    // =========================================================================
    // Flyway schema history verification
    // =========================================================================

    @Test
    void flywayHistoryContainsV005CatalogueMigration() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "SELECT version, description, success FROM flyway_schema_history WHERE version = '005'"
        );
        assertEquals(1, rows.size(), "Expected exactly one V005 entry in flyway_schema_history");
        Map<String, Object> row = rows.get(0);
        assertEquals("create catalogue tables", row.get("description"));
        assertEquals(true, row.get("success"));
    }

    @Test
    void flywayHistoryContainsV006SeedMigration() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "SELECT version, description, success FROM flyway_schema_history WHERE version = '006'"
        );
        assertEquals(1, rows.size(), "Expected exactly one V006 entry in flyway_schema_history");
        Map<String, Object> row = rows.get(0);
        assertEquals("seed root categories", row.get("description"));
        assertEquals(true, row.get("success"));
    }

    @Test
    void flywayNoFailedMigrations() {
        Long failedCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM flyway_schema_history WHERE success = false",
            Long.class
        );
        assertEquals(0L, failedCount, "No Flyway migration should have failed");
    }

    @Test
    void flywayOneEntryPerVersionedMigration() {
        List<Map<String, Object>> duplicates = jdbcTemplate.queryForList(
            "SELECT version, COUNT(*) AS cnt FROM flyway_schema_history " +
            "GROUP BY version HAVING COUNT(*) > 1"
        );
        assertTrue(duplicates.isEmpty(),
            "Each versioned migration should appear exactly once, but found duplicates: " + duplicates);
    }

    // =========================================================================
    // V006 — Seed root categories tests
    // =========================================================================

    private static final String SEED_SLUGS =
        "'fruits-vegetables','meat-poultry','dairy','beverages'," +
        "'grocery','frozen-foods','bakery','hygiene'";

    @Test
    void seedRootCategoriesCount() {
        Long count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM categories WHERE slug IN (" + SEED_SLUGS + ")",
            Long.class
        );
        assertEquals(8L, count);
    }

    @Test
    void seedRootCategoriesParentIsNull() {
        Long count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM categories WHERE slug IN (" + SEED_SLUGS + ") AND parent_id IS NULL",
            Long.class
        );
        assertEquals(8L, count);
    }

    @Test
    void seedRootCategoriesSortOrderUnique() {
        Long count = jdbcTemplate.queryForObject(
            "SELECT COUNT(DISTINCT sort_order) FROM categories WHERE slug IN (" + SEED_SLUGS + ")",
            Long.class
        );
        assertEquals(8L, count);
    }

    @Test
    void seedRootCategoriesAllActive() {
        Long count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM categories " +
            "WHERE slug IN (" + SEED_SLUGS + ") AND is_active = TRUE AND is_deleted = FALSE",
            Long.class
        );
        assertEquals(8L, count);
    }

    @Test
    void seedRootCategoriesLocalesPopulated() {
        Long count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM categories " +
            "WHERE slug IN (" + SEED_SLUGS + ") " +
            "AND name_fr IS NOT NULL AND name_fr <> '' " +
            "AND name_ar IS NOT NULL AND name_ar <> '' " +
            "AND name_en IS NOT NULL AND name_en <> ''",
            Long.class
        );
        assertEquals(8L, count);
    }

    @Test
    void seedRootCategoriesIdempotent() {
        Long countBefore = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM categories WHERE slug IN (" + SEED_SLUGS + ")", Long.class
        );

        // Re-run the INSERT from V006 — ON CONFLICT should prevent duplicates
        jdbcTemplate.execute(
            "INSERT INTO categories (name_fr, name_ar, name_en, slug, sort_order, is_active, is_deleted) " +
            "VALUES ('Fruits et Légumes','فواكه وخضروات','Fruits & Vegetables','fruits-vegetables',1,TRUE,FALSE) " +
            "ON CONFLICT (slug) DO NOTHING"
        );

        Long countAfter = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM categories WHERE slug IN (" + SEED_SLUGS + ")", Long.class
        );

        assertEquals(countBefore, countAfter);
    }

    @Test
    void seedRootCategoriesSlugsUnique() {
        Long distinctSlugs = jdbcTemplate.queryForObject(
            "SELECT COUNT(DISTINCT slug) FROM categories WHERE slug IN (" + SEED_SLUGS + ")",
            Long.class
        );
        assertEquals(8L, distinctSlugs, "Each seeded root category must have a unique slug");
    }

    @Test
    void seedRootCategoriesMatchMigrationValues() {
        // Spot-check the first and last seeded categories against V006 values
        Map<String, Object> fruits = jdbcTemplate.queryForMap(
            "SELECT name_fr, name_ar, name_en FROM categories WHERE slug = 'fruits-vegetables'"
        );
        assertEquals("Fruits et Légumes", fruits.get("name_fr"));
        assertEquals("فواكه وخضروات", fruits.get("name_ar"));
        assertEquals("Fruits & Vegetables", fruits.get("name_en"));

        Map<String, Object> hygiene = jdbcTemplate.queryForMap(
            "SELECT name_fr, name_ar, name_en FROM categories WHERE slug = 'hygiene'"
        );
        assertEquals("Hygiène", hygiene.get("name_fr"));
        assertEquals("نظافة", hygiene.get("name_ar"));
        assertEquals("Hygiene", hygiene.get("name_en"));
    }

    @Test
    void deleteCategoryWithProductCategoryRestricted() {
        jdbcTemplate.execute(
            "INSERT INTO categories (name_fr, name_ar, name_en, slug) " +
            "VALUES ('RESTRICT Cat', 'فئة', 'RESTRICT Cat', 'restrict_cat_" + UUID.randomUUID() + "')"
        );
        UUID categoryId = jdbcTemplate.queryForObject(
            "SELECT id FROM categories ORDER BY created_at DESC LIMIT 1", UUID.class);

        UUID orgId = insertTestOrganization();
        jdbcTemplate.execute(
            "INSERT INTO products (id, organization_id, name, slug, unit) " +
            "VALUES (gen_random_uuid(), '" + orgId + "', 'RESTRICT CatProd', 'restrict_catprod_" + UUID.randomUUID() + "', 'PIECE')"
        );
        UUID productId = jdbcTemplate.queryForObject(
            "SELECT id FROM products ORDER BY created_at DESC LIMIT 1", UUID.class);

        jdbcTemplate.execute(
            "INSERT INTO product_categories (product_id, category_id) " +
            "VALUES ('" + productId + "', '" + categoryId + "')"
        );

        Exception ex = assertThrows(Exception.class, () ->
            jdbcTemplate.execute("DELETE FROM categories WHERE id = '" + categoryId + "'")
        );

        assertTrue(
            ex.getMessage().contains("fk_product_categories_category")
        );
    }
}