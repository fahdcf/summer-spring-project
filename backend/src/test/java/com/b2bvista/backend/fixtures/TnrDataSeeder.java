package com.b2bvista.backend.fixtures;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class TnrDataSeeder {

    private final JdbcTemplate jdbcTemplate;

    public TnrDataSeeder(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void resetDatabase() {
        jdbcTemplate.execute("DELETE FROM product_categories");
        jdbcTemplate.execute("DELETE FROM product_localizations");
        jdbcTemplate.execute("DELETE FROM products");
        jdbcTemplate.execute("DELETE FROM categories WHERE slug = 'test-beverages'");
        jdbcTemplate.execute("DELETE FROM users WHERE clerk_user_id LIKE 'user_clerk_tnr_%'");
        jdbcTemplate.execute("DELETE FROM organizations WHERE slug IN ('acme-wholesale', 'global-retail')");
    }

    public void seedTnrBaseline() {
        resetDatabase();

        var supplierOrg = OrganizationFactory.defaultSupplier();
        var establishmentOrg = OrganizationFactory.defaultEstablishment();

        // 1. Seed Organizations
        jdbcTemplate.update(
            "INSERT INTO organizations (id, type, name, slug, status) VALUES (?, ?, ?, ?, 'ACTIVE')",
            supplierOrg.id(), supplierOrg.type(), supplierOrg.name(), supplierOrg.slug()
        );

        jdbcTemplate.update(
            "INSERT INTO organizations (id, type, name, slug, status) VALUES (?, ?, ?, ?, 'ACTIVE')",
            establishmentOrg.id(), establishmentOrg.type(), establishmentOrg.name(), establishmentOrg.slug()
        );

        // 2. Seed Category
        var category = CategoryFactory.createBeverages();
        jdbcTemplate.update(
            "INSERT INTO categories (id, name_fr, name_ar, name_en, slug) VALUES (?, ?, ?, ?, ?)",
            category.id(), category.nameFr(), category.nameAr(), category.nameEn(), category.slug()
        );

        // 3. Seed Product
        var product = ProductFactory.createWidget(supplierOrg.id());
        jdbcTemplate.update(
            "INSERT INTO products (id, organization_id, name, slug, sku, base_price, unit, publication_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            product.id(), product.organizationId(), product.name(), product.slug(), product.sku(), product.basePrice(), product.unit(), product.publicationStatus()
        );

        // 4. Seed Product Category Junction
        jdbcTemplate.update(
            "INSERT INTO product_categories (id, product_id, category_id) VALUES (?, ?, ?)",
            UUID.randomUUID(), product.id(), category.id()
        );
    }
}