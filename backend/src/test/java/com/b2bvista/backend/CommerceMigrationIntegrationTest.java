package com.b2bvista.backend; 
import java.util.UUID; 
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
import static org.junit.jupiter.api.Assertions.assertEquals; 
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
@ActiveProfiles("test")
@SpringBootTest
@Testcontainers
class CommerceMigrationIntegrationTest {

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
    JdbcTemplate jdbc;

    private String uuid() {
        return UUID.randomUUID().toString();
    }

    private void insert(String sql) {
        jdbc.execute(sql);
    }

    private void expectRestricted(String fkHint, String deleteSql) {
        Exception ex = assertThrows(Exception.class, () -> jdbc.execute(deleteSql));
        assertTrue(ex.getMessage().toLowerCase().contains(fkHint.toLowerCase()),
                "Expected FK restriction (" + fkHint + "), got: " + ex.getMessage());
    }

    private UUID org() {
        String id = uuid();
        insert("INSERT INTO organizations (id, type, name, slug, status) " +
                "VALUES ('" + id + "', 'SUPPLIER', 'Org', 'org_" + uuid() + "', 'ACTIVE')");
        return UUID.fromString(id);
    }

    private UUID user(UUID organizationId) {
        String id = uuid();
        insert("INSERT INTO users (id, clerk_user_id, organization_id, role, preferred_locale, status) " +
                "VALUES ('" + id + "', 'clerk_" + uuid() + "', '" + organizationId + "', 'MANAGER', 'fr', 'ACTIVE')");
        return UUID.fromString(id);
    }

    private UUID product(UUID organizationId) {
        String id = uuid();
        insert("INSERT INTO products (id, organization_id, name, slug, unit, publication_status) " +
                "VALUES ('" + id + "', '" + organizationId + "', 'Prod', 'prod_" + uuid() + "', 'PIECE', 'PUBLISHED')");
        return UUID.fromString(id);
    }
    @Test 
    void contextLoadsAndFlywayMigrates() { 
        assertTrue(postgres.isRunning()); 
    } 
    @Test 
    void allCommerceTablesExist() { 
        String[] tables = {"carts", "cart_items", "order_groups", "orders", 
                "order_lines", "product_snapshots", "user_snapshots", "order_event_logs"}; 
        for (String t : tables) { 
            Long c = jdbc.queryForObject( 
                    "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = ?", 
                    Long.class, t); 
            assertEquals(1L, c, "missing table " + t); 
        } 
    } 
    @Test 
    void snapshotsHaveNoSoftDeleteColumn() { 
        for (String t : new String[]{"product_snapshots", "user_snapshots"}) { 
            Long c = jdbc.queryForObject( 
                    "SELECT COUNT(*) FROM information_schema.columns " + 
                            "WHERE table_name = ? AND column_name = 'is_deleted'", 
                    Long.class, t); 
            assertEquals(0L, c, t + " must not have is_deleted"); 
        } 
    } 
    @Test 
    void flywayHistoryContainsV010() { 
        Long c = jdbc.queryForObject( 
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '010'", Long.class); 
        assertEquals(1L, c); 
        Long failed = jdbc.queryForObject( 
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = false", Long.class); 
        assertEquals(0L, failed); 
    } 
    @Test 
    void duplicateProductInSameCartRejected() { 
        UUID orgId = org(); 
        UUID owner = user(orgId); 
        UUID prod = product(orgId); 
        String cart = uuid(); 
        insert("INSERT INTO carts (id, owner_user_id, organization_id) " + 
                "VALUES ('" + cart + "', '" + owner + "', '" + orgId + "')"); 
        insert("INSERT INTO cart_items (id, cart_id, product_id, quantity, unit_price, currency) " + 
                "VALUES ('" + uuid() + "', '" + cart + "', '" + prod + "', 2, 10.00, 'MAD')"); 
        Exception ex = assertThrows(Exception.class, () -> 
            insert("INSERT INTO cart_items (id, cart_id, product_id, quantity, unit_price, currency) " + 
                "VALUES ('" + uuid() + "', '" + cart + "', '" + prod + "', 5, 10.00, 'MAD')")); 
        assertTrue(ex.getMessage().contains("uq_cart_items_cart_product"), 
                "Duplicate product in same cart must be blocked: " + ex.getMessage()); 
    } 
    @Test 
    void deletingCartCascadesToCartItems() { 
        UUID orgId = org(); 
        UUID owner = user(orgId); 
        UUID prod = product(orgId); 
        String cart = uuid(); 
        insert("INSERT INTO carts (id, owner_user_id, organization_id) " + 
                "VALUES ('" + cart + "', '" + owner + "', '" + orgId + "')"); 
        insert("INSERT INTO cart_items (id, cart_id, product_id, quantity, unit_price, currency) " + 
                "VALUES ('" + uuid() + "', '" + cart + "', '" + prod + "', 2, 10.00, 'MAD')"); 
        insert("DELETE FROM carts WHERE id = '" + cart + "'"); 
        Long remaining = jdbc.queryForObject( 
                "SELECT COUNT(*) FROM cart_items WHERE cart_id = '" + cart + "'", Long.class); 
        assertEquals(0L, remaining); 
    } 
    @Test 
    void deleteOrderGroupRestrictedWhenOrderExists() { 
        UUID orgId = org(); 
        UUID buyer = user(orgId); 
        UUID supplier = org(); 
        String og = uuid(); 
        insert("INSERT INTO order_groups (id, buyer_user_id, buyer_organization_id, currency) " + 
                "VALUES ('" + og + "', '" + buyer + "', '" + orgId + "', 'MAD')"); 
        insert("INSERT INTO orders (id, order_group_id, supplier_organization_id, status, commission_status, currency) " + 
                "VALUES ('" + uuid() + "', '" + og + "', '" + supplier + "', 'PENDING', 'PENDING', 'MAD')"); 
        expectRestricted("fk_orders_order_group", "DELETE FROM order_groups WHERE id = '" + og + "'"); 
    } 
    @Test 
    void deleteOrderRestrictedWhenOrderLineExists() { 
        UUID orgId = org(); 
        UUID buyer = user(orgId); 
        UUID supplier = org(); 
        UUID prod = product(orgId); 
        String og = uuid(), order = uuid(), snap = uuid(); 
        insert("INSERT INTO order_groups (id, buyer_user_id, buyer_organization_id, currency) " + 
                "VALUES ('" + og + "', '" + buyer + "', '" + orgId + "', 'MAD')"); 
        insert("INSERT INTO orders (id, order_group_id, supplier_organization_id, status, commission_status, currency) " + 
                "VALUES ('" + order + "', '" + og + "', '" + supplier + "', 'PENDING', 'PENDING', 'MAD')"); 
        insert("INSERT INTO product_snapshots (id, source_product_id, organization_id) " + 
                "VALUES ('" + snap + "', '" + prod + "', '" + orgId + "')"); 
        insert("INSERT INTO order_lines (id, order_id, product_snapshot_id, quantity, unit_price, line_total, currency) " + 
                "VALUES ('" + uuid() + "', '" + order + "', '" + snap + "', 1, 10.00, 10.00, 'MAD')"); 
        expectRestricted("fk_order_lines_order", "DELETE FROM orders WHERE id = '" + order + "'"); 
    } 
    @Test 
    void deleteOrderRestrictedWhenEventLogExists() { 
        UUID orgId = org(); 
        UUID buyer = user(orgId); 
        UUID supplier = org(); 
        String og = uuid(), order = uuid(), usnap = uuid(); 
        insert("INSERT INTO order_groups (id, buyer_user_id, buyer_organization_id, currency) " + 
                "VALUES ('" + og + "', '" + buyer + "', '" + orgId + "', 'MAD')"); 
        insert("INSERT INTO orders (id, order_group_id, supplier_organization_id, status, commission_status, currency) " + 
                "VALUES ('" + order + "', '" + og + "', '" + supplier + "', 'PENDING', 'PENDING', 'MAD')"); 
        insert("INSERT INTO user_snapshots (id, source_user_id, organization_id) " + 
                "VALUES ('" + usnap + "', '" + buyer + "', '" + orgId + "')"); 
        insert("INSERT INTO order_event_logs (id, order_id, actor_type, actor_user_snapshot_id, event_type) " + 
                "VALUES ('" + uuid() + "', '" + order + "', 'BUYER', '" + usnap + "', 'CREATED')"); 
        expectRestricted("fk_order_event_logs_order", "DELETE FROM orders WHERE id = '" + order + "'"); 
    } 
    @Test 
    void deleteProductSnapshotRestrictedWhenOrderLineExists() { 
        UUID orgId = org(); 
        UUID buyer = user(orgId); 
        UUID supplier = org(); 
        UUID prod = product(orgId); 
        String og = uuid(), order = uuid(), snap = uuid(); 
        insert("INSERT INTO order_groups (id, buyer_user_id, buyer_organization_id, currency) " + 
                "VALUES ('" + og + "', '" + buyer + "', '" + orgId + "', 'MAD')"); 
        insert("INSERT INTO orders (id, order_group_id, supplier_organization_id, status, commission_status, currency) " + 
                "VALUES ('" + order + "', '" + og + "', '" + supplier + "', 'PENDING', 'PENDING', 'MAD')"); 
        insert("INSERT INTO product_snapshots (id, source_product_id, organization_id) " + 
                "VALUES ('" + snap + "', '" + prod + "', '" + orgId + "')"); 
        insert("INSERT INTO order_lines (id, order_id, product_snapshot_id, quantity, unit_price, line_total, currency) " + 
                "VALUES ('" + uuid() + "', '" + order + "', '" + snap + "', 1, 10.00, 10.00, 'MAD')"); 
        expectRestricted("fk_order_lines_product_snapshot", "DELETE FROM product_snapshots WHERE id = '" + snap + "'"); 
    } 
    @Test 
    void deleteUserSnapshotRestrictedWhenEventLogExists() { 
        UUID orgId = org(); 
        UUID buyer = user(orgId); 
        UUID supplier = org(); 
        String og = uuid(), order = uuid(), usnap = uuid(); 
        insert("INSERT INTO order_groups (id, buyer_user_id, buyer_organization_id, currency) " + 
                "VALUES ('" + og + "', '" + buyer + "', '" + orgId + "', 'MAD')"); 
        insert("INSERT INTO orders (id, order_group_id, supplier_organization_id, status, commission_status, currency) " + 
                "VALUES ('" + order + "', '" + og + "', '" + supplier + "', 'PENDING', 'PENDING', 'MAD')"); 
        insert("INSERT INTO user_snapshots (id, source_user_id, organization_id) " + 
                "VALUES ('" + usnap + "', '" + buyer + "', '" + orgId + "')"); 
        insert("INSERT INTO order_event_logs (id, order_id, actor_type, actor_user_snapshot_id, event_type) " + 
                "VALUES ('" + uuid() + "', '" + order + "', 'BUYER', '" + usnap + "', 'CREATED')"); 
        expectRestricted("fk_order_event_logs_actor_user_snapshot", "DELETE FROM user_snapshots WHERE id = '" + usnap + "'"); 
    } 
}
