package com.b2bvista.backend.commerce;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CheckoutIntegrationTest {
    private static PostgreSQLContainer<?> container;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private UUID establishment;
    private UUID supplier;
    private UUID secondSupplier;
    private UUID product;
    private UUID secondProduct;
    private String buyer;
    private String seller;
    private String outsider;
    private String staff;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        String localUrl = System.getenv("B2BVISTA_TEST_DATABASE_URL");
        if (localUrl != null && !localUrl.isBlank()) {
            registry.add("spring.datasource.url", () -> localUrl);
            registry.add("spring.datasource.username", () -> System.getenv().getOrDefault("B2BVISTA_TEST_DATABASE_USER", "postgres"));
            registry.add("spring.datasource.password", () -> System.getenv().getOrDefault("B2BVISTA_TEST_DATABASE_PASSWORD", ""));
        } else {
            container = new PostgreSQLContainer<>("postgres:16-alpine");
            container.start();
            registry.add("spring.datasource.url", container::getJdbcUrl);
            registry.add("spring.datasource.username", container::getUsername);
            registry.add("spring.datasource.password", container::getPassword);
        }
    }

    @AfterAll
    static void stopContainer() {
        if (container != null) container.stop();
    }

    @BeforeEach
    void setup() {
        establishment = organization("ESTABLISHMENT", "Restaurant", "12 Market Street");
        supplier = organization("SUPPLIER", "First Supplier", null);
        secondSupplier = organization("SUPPLIER", "Second Supplier", null);
        buyer = user(establishment, "OWNER");
        seller = user(supplier, "OWNER");
        outsider = user(organization("ESTABLISHMENT", "Another Restaurant", null), "OWNER");
        staff = user(establishment, "STAFF");
        product = product(supplier, "Olive oil");
        secondProduct = product(secondSupplier, "Rice");
    }

    @Test
    void buyerAndSupplierCompleteAnOrderAndAuditItsHistory() throws Exception {
        mvc.perform(get("/api/v1/marketplace/products/{id}", product)).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Olive oil"));
        mvc.perform(get("/api/v1/establishment/orders")).andExpect(status().isUnauthorized());
        add(product, 2);
        add(secondProduct, 1);
        UUID key = UUID.randomUUID();
        var placed = checkout(key).getResponse();
        assertThat(placed.getStatus()).isEqualTo(201);
        String receipt = placed.getContentAsString();
        assertThat(JsonPath.<List<?>>read(receipt, "$.orders")).hasSize(2);
        assertThat(JsonPath.<Number>read(receipt, "$.total").doubleValue()).isEqualTo(30.0);
        var replay = checkout(key).getResponse();
        assertThat(replay.getStatus()).isEqualTo(200);
        assertThat(replay.getContentAsString()).isEqualTo(receipt);

        String query = "$.orders[?(@.supplierId == '" + supplier + "')].id";
        String orderId = JsonPath.<List<String>>read(receipt, query).getFirst();
        String secondOrder = JsonPath.<List<String>>read(receipt,
                "$.orders[?(@.supplierId == '" + secondSupplier + "')].id").getFirst();
        String buyerBase = "/api/v1/establishment/orders/";
        String sellerBase = "/api/v1/supplier/orders/";

        mvc.perform(get("/api/v1/establishment/cart").with(jwt().jwt(t -> t.subject(buyer))))
                .andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/v1/establishment/orders").with(jwt().jwt(t -> t.subject(buyer))))
                .andExpect(jsonPath("$.content.length()").value(2));
        mvc.perform(get("/api/v1/supplier/orders").with(jwt().jwt(t -> t.subject(seller))))
                .andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(get(buyerBase + orderId).with(jwt().jwt(t -> t.subject(outsider))))
                .andExpect(status().isNotFound());
        mvc.perform(get(sellerBase + secondOrder).with(jwt().jwt(t -> t.subject(seller))))
                .andExpect(status().isNotFound());
        mvc.perform(post(buyerBase + secondOrder + "/cancel").with(jwt().jwt(t -> t.subject(staff))))
                .andExpect(status().isForbidden());
        mvc.perform(post(buyerBase + secondOrder + "/cancel").with(jwt().jwt(t -> t.subject(buyer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order.status").value("CANCELLED"))
                .andExpect(jsonPath("$.commissionStatus").value("CANCELLED"));

        for (String next : List.of("CONFIRMED", "IN_PREPARATION", "SHIPPED", "DELIVERED")) {
            mvc.perform(patch(sellerBase + orderId + "/status").with(jwt().jwt(t -> t.subject(seller)))
                    .contentType("application/json").content("{\"status\":\"" + next + "\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.order.status").value(next));
        }
        mvc.perform(post(buyerBase + orderId + "/cancel").with(jwt().jwt(t -> t.subject(buyer))))
                .andExpect(status().isUnprocessableEntity());

        jdbc.update("UPDATE organizations SET address = 'New address' WHERE id = ?", establishment);
        jdbc.update("UPDATE products SET name = 'Renamed', base_price = 50 WHERE id = ?", product);
        mvc.perform(get(buyerBase + orderId).with(jwt().jwt(t -> t.subject(buyer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].name").value("Olive oil"))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(10.0))
                .andExpect(jsonPath("$.deliveryAddress").value("12 Market Street"))
                .andExpect(jsonPath("$.commissionAmount").value(1.0))
                .andExpect(jsonPath("$.commissionStatus").value("EARNED"))
                .andExpect(jsonPath("$.events.length()").value(5));
    }

    @Test
    void checkoutRejectsAnUnavailableItemWithoutConsumingTheCart() throws Exception {
        add(product, 1);
        jdbc.update("UPDATE products SET is_active = FALSE WHERE id = ?", product);
        var response = checkout(UUID.randomUUID()).getResponse();
        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(JsonPath.<String>read(response.getContentAsString(), "$.code")).isEqualTo("PRODUCT_UNAVAILABLE");
        mvc.perform(get("/api/v1/establishment/cart").with(jwt().jwt(t -> t.subject(buyer))))
                .andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get("/api/v1/establishment/orders").with(jwt().jwt(t -> t.subject(buyer))))
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void validatesRequestAndRestrictsCommissionConfiguration() throws Exception {
        add(product, 1);
        mvc.perform(options("/api/v1/establishment/checkout")
                .header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type,idempotency-key"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
        mvc.perform(post("/api/v1/establishment/checkout").with(jwt().jwt(t -> t.subject(buyer))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/establishment/checkout").with(jwt().jwt(t -> t.subject(buyer)))
                .header("Idempotency-Key", UUID.randomUUID().toString()).contentType("application/json")
                .content("{\"cartUpdatedAt\":\"2000-01-01T00:00:00Z\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CART_CHANGED"));
        jdbc.update("UPDATE organizations SET address = NULL WHERE id = ?", establishment);
        assertThat(checkout(UUID.randomUUID()).getResponse().getStatus()).isEqualTo(422);
        jdbc.update("UPDATE organizations SET address = '45 Main Street' WHERE id = ?", establishment);
        var first = checkout(UUID.randomUUID()).getResponse();
        assertThat(first.getStatus()).isEqualTo(201);
        String firstId = JsonPath.read(first.getContentAsString(), "$.orders[0].id");

        String admin = user(organization("SUPPLIER", "Platform test", null), "SUPERADMIN");
        String commissions = "/api/v1/admin/commission";
        mvc.perform(get(commissions).with(jwt().jwt(t -> t.subject(buyer))))
                .andExpect(status().isForbidden());
        mvc.perform(put(commissions + "/rate").with(jwt().jwt(t -> t.subject(seller)))
                .contentType("application/json").content("{\"rate\":0.10}"))
                .andExpect(status().isForbidden());
        try {
            mvc.perform(put(commissions + "/rate").with(jwt().jwt(t -> t.subject(admin)))
                    .contentType("application/json").content("{\"rate\":0.10}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.rate").value(0.10));
            add(product, 1);
            var second = checkout(UUID.randomUUID()).getResponse();
            assertThat(second.getStatus()).isEqualTo(201);
            String secondId = JsonPath.read(second.getContentAsString(), "$.orders[0].id");
            mvc.perform(get("/api/v1/establishment/orders/" + firstId).with(jwt().jwt(t -> t.subject(buyer))))
                    .andExpect(jsonPath("$.commissionAmount").value(0.50));
            mvc.perform(get("/api/v1/establishment/orders/" + secondId).with(jwt().jwt(t -> t.subject(buyer))))
                    .andExpect(jsonPath("$.commissionAmount").value(1.00));
            mvc.perform(get(commissions).with(jwt().jwt(t -> t.subject(admin))))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.rate").value(0.10));
        } finally {
            jdbc.update("UPDATE platform_settings SET value = '0.05', updated_by = NULL WHERE key = 'commission_rate'");
        }
    }

    @Test
    void concurrentRequestsWithDifferentKeysCreateOneOrder() throws Exception {
        add(product, 1);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> {
                start.await();
                return checkout(UUID.randomUUID()).getResponse().getStatus();
            });
            var second = executor.submit(() -> {
                start.await();
                return checkout(UUID.randomUUID()).getResponse().getStatus();
            });
            start.countDown();
            assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 422);
        }
        mvc.perform(get("/api/v1/establishment/orders").with(jwt().jwt(t -> t.subject(buyer))))
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    private UUID organization(String type, String name, String address) {
        return jdbc.queryForObject("""
                INSERT INTO organizations(type,name,slug,status,address)
                VALUES (?,?,?,'ACTIVE',?) RETURNING id
                """, UUID.class, type, name, UUID.randomUUID().toString(), address);
    }

    private String user(UUID org, String role) {
        String subject = "test-" + UUID.randomUUID();
        jdbc.update("INSERT INTO users(clerk_user_id,organization_id,role,status) VALUES (?,?,?,'ACTIVE')", subject, org, role);
        return subject;
    }

    private UUID product(UUID org, String name) {
        return jdbc.queryForObject("""
                INSERT INTO products(organization_id,name,slug,base_price,publication_status,unit)
                VALUES (?,?,?,10,'PUBLISHED','KG') RETURNING id
                """, UUID.class, org, name, UUID.randomUUID().toString());
    }

    private void add(UUID id, int quantity) throws Exception {
        mvc.perform(post("/api/v1/establishment/cart/items").with(jwt().jwt(t -> t.subject(buyer)))
                .contentType("application/json")
                .content("{\"productId\":\"" + id + "\",\"quantity\":" + quantity + "}"))
                .andExpect(status().isOk());
    }

    private MvcResult checkout(UUID key) throws Exception {
        return mvc.perform(post("/api/v1/establishment/checkout").with(jwt().jwt(t -> t.subject(buyer)))
                .header("Idempotency-Key", key.toString()).contentType("application/json")
                .content("{\"notes\":\"Leave at reception\"}")).andReturn();
    }
}
