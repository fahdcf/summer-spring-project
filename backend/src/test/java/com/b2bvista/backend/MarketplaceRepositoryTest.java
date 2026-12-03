package com.b2bvista.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.b2bvista.backend.application.port.out.MarketplaceRepositoryPort;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductLocalizationEntity;
import com.b2bvista.backend.infrastructure.persistence.mapper.ProductLocalizationMapper;
import com.b2bvista.backend.infrastructure.persistence.mapper.ProductMapper;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductLocalizationRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductRepository;
import jakarta.persistence.EntityManager;

@ActiveProfiles("test")
@SpringBootTest
@Testcontainers
@Transactional
class MarketplaceRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired private MarketplaceRepositoryPort marketplaceRepositoryPort;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrganizationJpaRepository organizationRepository;
    @Autowired private ProductLocalizationRepository productLocalizationRepository;
    @Autowired private ProductMapper productMapper;
    @Autowired private ProductLocalizationMapper productLocalizationMapper;
    @Autowired private EntityManager entityManager;

    private OrganizationJpaEntity supplier1;
    private OrganizationJpaEntity supplier2;

    @BeforeEach
    void setUp() {
        supplier1 = createOrganization("supplier-1-" + UUID.randomUUID());
        supplier2 = createOrganization("supplier-2-" + UUID.randomUUID());
    }

    // =========================================================================
    // Published products filtering
    // =========================================================================

    @Test
    void findPublishedProductsExcludesDrafts() {
        // Create published product
        ProductEntity published = createProduct(supplier1, "Published", PublicationStatus.PUBLISHED, true, false);
        // Create draft product
        ProductEntity draft = createProduct(supplier1, "Draft", PublicationStatus.DRAFT, true, false);

        Page<Product> results = marketplaceRepositoryPort.findPublishedProducts(PageRequest.of(0, 20));

        assertThat(results.getContent())
                .hasSize(1)
                .allMatch(p -> p.publicationStatus() == PublicationStatus.PUBLISHED)
                .noneMatch(p -> p.id().equals(draft.getId()));
    }

    @Test
    void findPublishedProductsExcludesDeleted() {
        // Create published product
        ProductEntity published = createProduct(supplier1, "Published", PublicationStatus.PUBLISHED, true, false);
        // Create soft-deleted product
        ProductEntity deleted = createProduct(supplier1, "Deleted", PublicationStatus.PUBLISHED, true, true);

        Page<Product> results = marketplaceRepositoryPort.findPublishedProducts(PageRequest.of(0, 20));

        assertThat(results.getContent())
                .noneMatch(p -> p.deleted());
    }

    @Test
    void findPublishedProductsExcludesInactive() {
        // Create active published product
        ProductEntity active = createProduct(supplier1, "Active", PublicationStatus.PUBLISHED, true, false);
        // Create inactive published product
        ProductEntity inactive = createProduct(supplier1, "Inactive", PublicationStatus.PUBLISHED, false, false);

        Page<Product> results = marketplaceRepositoryPort.findPublishedProducts(PageRequest.of(0, 20));

        assertThat(results.getContent())
                .allMatch(Product::active);
    }

    @Test
    void findPublishedProductsPagination() {
        // Create 25 published products
        for (int i = 0; i < 25; i++) {
            createProduct(supplier1, "Product " + i, PublicationStatus.PUBLISHED, true, false);
        }

        Page<Product> page0 = marketplaceRepositoryPort.findPublishedProducts(PageRequest.of(0, 16));
        Page<Product> page1 = marketplaceRepositoryPort.findPublishedProducts(PageRequest.of(1, 16));

        assertThat(page0.getContent()).hasSize(16);
        assertThat(page1.getContent()).hasSize(9);
        assertThat(page0.getTotalElements()).isEqualTo(25);
        assertThat(page0.hasNext()).isTrue();
        assertThat(page1.hasNext()).isFalse();
    }

    // =========================================================================
    // Products of week filtering
    // =========================================================================

    @Test
    void findProductsOfWeekReturnsOnlyRecentProducts() {
        OffsetDateTime now = OffsetDateTime.now();
        // Create product updated within 7 days
        ProductEntity recent = createProduct(supplier1, "Recent", PublicationStatus.PUBLISHED, true, false, now.minusDays(2));

        // Create product updated more than 7 days ago
        createProduct(supplier1, "Old", PublicationStatus.PUBLISHED, true, false, now.minusDays(10));

        List<Product> results = marketplaceRepositoryPort.findProductsOfWeek();

        assertThat(results)
                .hasSize(1)
                .allMatch(p -> p.id().equals(recent.getId()));
    }

    @Test
    void findProductsOfWeekReturnsMax8() {
        OffsetDateTime now = OffsetDateTime.now();
        // Create 12 products updated within 7 days
        for (int i = 0; i < 12; i++) {
            createProduct(supplier1, "Product " + i, PublicationStatus.PUBLISHED, true, false, now.minusDays(1));
        }

        List<Product> results = marketplaceRepositoryPort.findProductsOfWeek();

        assertThat(results).hasSize(8);
    }

    @Test
    void findProductsOfWeekSortedByUpdatedAtDesc() {
        OffsetDateTime now = OffsetDateTime.now();
        // Create products with different update times
        ProductEntity p1 = createProduct(supplier1, "P1", PublicationStatus.PUBLISHED, true, false, now.minusDays(1));

        ProductEntity p2 = createProduct(supplier1, "P2", PublicationStatus.PUBLISHED, true, false, now.minusDays(2));

        ProductEntity p3 = createProduct(supplier1, "P3", PublicationStatus.PUBLISHED, true, false, now.minusHours(12)); // Most recent

        List<Product> results = marketplaceRepositoryPort.findProductsOfWeek();

        assertThat(results)
                .hasSize(3)
                .extracting(Product::id)
                .containsExactly(p3.getId(), p1.getId(), p2.getId());
    }

    // =========================================================================
    // Popular suppliers filtering
    // =========================================================================

    @Test
    void findPopularSupplierIdsOrdersByProductCount() {
        // Supplier 1 has 3 published products
        createProduct(supplier1, "P1", PublicationStatus.PUBLISHED, true, false);
        createProduct(supplier1, "P2", PublicationStatus.PUBLISHED, true, false);
        createProduct(supplier1, "P3", PublicationStatus.PUBLISHED, true, false);

        // Supplier 2 has 2 published products
        createProduct(supplier2, "P4", PublicationStatus.PUBLISHED, true, false);
        createProduct(supplier2, "P5", PublicationStatus.PUBLISHED, true, false);

        List<UUID> results = marketplaceRepositoryPort.findPopularSupplierIds(10);

        assertThat(results)
                .hasSize(2)
                .containsExactly(supplier1.getId(), supplier2.getId());
    }

    @Test
    void findPopularSupplierIdsReturnsMax6() {
        // Create 10 suppliers with published products
        for (int i = 0; i < 10; i++) {
            OrganizationJpaEntity org = createOrganization("supplier-" + i);
            createProduct(org, "Product", PublicationStatus.PUBLISHED, true, false);
        }

        List<UUID> results = marketplaceRepositoryPort.findPopularSupplierIds(6);

        assertThat(results).hasSize(6);
    }

    // =========================================================================
    // Product detail retrieval
    // =========================================================================

    @Test
    void findPublishedProductByIdReturnsPublishedOnly() {
        ProductEntity published = createProduct(supplier1, "Published", PublicationStatus.PUBLISHED, true, false);
        ProductEntity draft = createProduct(supplier1, "Draft", PublicationStatus.DRAFT, true, false);

        assertThat(marketplaceRepositoryPort.findPublishedProductById(published.getId())).isPresent();
        assertThat(marketplaceRepositoryPort.findPublishedProductById(draft.getId())).isEmpty();
    }

    @Test
    void findPublishedProductByIdExcludesDeleted() {
        ProductEntity published = createProduct(supplier1, "Published", PublicationStatus.PUBLISHED, true, false);
        ProductEntity deleted = createProduct(supplier1, "Deleted", PublicationStatus.PUBLISHED, true, true);

        assertThat(marketplaceRepositoryPort.findPublishedProductById(published.getId())).isPresent();
        assertThat(marketplaceRepositoryPort.findPublishedProductById(deleted.getId())).isEmpty();
    }

    @Test
    void findPublishedProductByIdExcludesInactive() {
        ProductEntity active = createProduct(supplier1, "Active", PublicationStatus.PUBLISHED, true, false);
        ProductEntity inactive = createProduct(supplier1, "Inactive", PublicationStatus.PUBLISHED, false, false);

        assertThat(marketplaceRepositoryPort.findPublishedProductById(active.getId())).isPresent();
        assertThat(marketplaceRepositoryPort.findPublishedProductById(inactive.getId())).isEmpty();
    }

    // =========================================================================
    // Localizations and categories
    // =========================================================================

    @Test
    void findLocalizationsByProductId() {
        ProductEntity product = createProduct(supplier1, "Product", PublicationStatus.PUBLISHED, true, false);

        ProductLocalizationEntity frLoc = new ProductLocalizationEntity();
        frLoc.setProduct(product);
        frLoc.setLanguage("fr");
        frLoc.setName("Produit");
        frLoc.setDescription("Description FR");
        productLocalizationRepository.save(frLoc);

        ProductLocalizationEntity enLoc = new ProductLocalizationEntity();
        enLoc.setProduct(product);
        enLoc.setLanguage("en");
        enLoc.setName("Product");
        enLoc.setDescription("Description EN");
        productLocalizationRepository.save(enLoc);

        List<ProductLocalization> results = marketplaceRepositoryPort.findLocalizationsByProductId(product.getId());

        assertThat(results)
                .hasSize(2)
                .extracting(ProductLocalization::language)
                .containsExactlyInAnyOrder("fr", "en");
    }

    // =========================================================================
    // Helper methods
    // =========================================================================

    private OrganizationJpaEntity createOrganization(String name) {
        OrganizationJpaEntity org = new OrganizationJpaEntity();
        org.setType(OrganizationType.SUPPLIER);
        org.setName(name);
        org.setSlug(name);
        org.setStatus(OrganizationStatus.ACTIVE);
        org.setDeleted(false);
        return organizationRepository.saveAndFlush(org);
    }

    private ProductEntity createProduct(
            OrganizationJpaEntity org,
            String name,
            PublicationStatus status,
            boolean active,
            boolean deleted
    ) {
        return createProduct(org, name, status, active, deleted, null);
    }

    private ProductEntity createProduct(
            OrganizationJpaEntity org,
            String name,
            PublicationStatus status,
            boolean active,
            boolean deleted,
            OffsetDateTime updatedAt
    ) {
        ProductEntity product = new ProductEntity();
        product.setOrganization(org);
        product.setName(name);
        product.setSlug(name.toLowerCase().replace(" ", "-") + "-" + UUID.randomUUID());
        product.setSku("SKU-" + UUID.randomUUID());
        product.setBasePrice(new BigDecimal("29.99"));
        product.setCurrency("MAD");
        product.setUnit(ProductUnit.PIECE);
        product.setPublicationStatus(status);
        product.setActive(active);
        product.setDeleted(deleted);

        ProductEntity saved = productRepository.saveAndFlush(product);

        if (saved.isActive() != active || saved.isDeleted() != deleted) {
            saved.setActive(active);
            saved.setDeleted(deleted);
            saved = productRepository.saveAndFlush(saved);
        }

        if (updatedAt != null) {
            forceUpdatedAt(saved.getId(), updatedAt);
            entityManager.clear();
            saved = productRepository.findById(saved.getId()).orElseThrow();
        }

        return saved;
    }

    private void forceUpdatedAt(UUID productId, OffsetDateTime updatedAt) {
        entityManager.createNativeQuery("UPDATE products SET updated_at = :updatedAt WHERE id = :productId")
                .setParameter("updatedAt", updatedAt)
                .setParameter("productId", productId)
                .executeUpdate();
    }
}
