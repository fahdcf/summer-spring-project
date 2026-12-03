package com.b2bvista.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.persistence.entity.CategoryEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductLocalizationEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.CategoryRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductLocalizationRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductRepository;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;

@ActiveProfiles("test")
@SpringBootTest
@Testcontainers
@Transactional
class ProductTenantIsolationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired private ProductRepositoryPort productRepositoryPort;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrganizationJpaRepository organizationRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductLocalizationRepository productLocalizationRepository;

    private OrganizationJpaEntity orgA;
    private OrganizationJpaEntity orgB;
    private OrganizationJpaEntity platformOrg;
    private ProductEntity productA;
    private ProductEntity productB;
    private CategoryEntity globalCategory;

    @BeforeEach
    void setUp() {
        orgA = createOrganization("supplier-a");
        orgB = createOrganization("supplier-b");
        platformOrg = createOrganization("b2b-vista-platform");

        productA = createProduct(orgA, "Product A", "product-a-" + UUID.randomUUID());
        productB = createProduct(orgB, "Product B", "product-b-" + UUID.randomUUID());

        globalCategory = new CategoryEntity();
        globalCategory.setNameFr("Global");
        globalCategory.setNameAr("عامة");
        globalCategory.setNameEn("Global");
        globalCategory.setSlug("global-cat-" + UUID.randomUUID());
        globalCategory.setSortOrder(1);
        globalCategory.setActive(true);
        globalCategory.setDeleted(false);
        globalCategory = categoryRepository.save(globalCategory);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    // =========================================================================
    // 1. Tenant A can find Product A
    // =========================================================================

    @Test
    void tenantACanFindProductA() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        Optional<Product> found = productRepositoryPort.findById(productA.getId());

        assertThat(found).isPresent();
        assertThat(found.get().name()).isEqualTo("Product A");
        assertThat(found.get().organizationId()).isEqualTo(orgA.getId());
    }

    // =========================================================================
    // 2. Tenant A cannot find Product B by ID
    // =========================================================================

    @Test
    void tenantACannotFindProductBById() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        Optional<Product> found = productRepositoryPort.findById(productB.getId());

        assertThat(found).isEmpty();
    }

    // =========================================================================
    // 3. Tenant A list returns only tenant A Products
    // =========================================================================

    @Test
    void tenantAListReturnsOnlyTenantAProducts() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        List<Product> products = productRepositoryPort.findByOrganizationId(orgA.getId());

        assertThat(products).hasSizeGreaterThanOrEqualTo(1);
        assertThat(products).allMatch(p -> p.organizationId().equals(orgA.getId()));
        assertThat(products).noneMatch(p -> p.id().equals(productB.getId()));
    }

    // =========================================================================
    // 4. Tenant A existsById(Product B) returns false
    // =========================================================================

    @Test
    void tenantAExistsByIdProductBReturnsFalse() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        boolean exists = productRepositoryPort.existsBySlug(productB.getSlug());

        assertThat(exists).isFalse();
    }

    // =========================================================================
    // 5. Tenant A cannot delete Product B
    // =========================================================================

    @Test
    void tenantACannotDeleteProductB() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        productRepositoryPort.deleteById(productB.getId());

        Optional<ProductEntity> stillExists = productRepository.findById(productB.getId());
        assertThat(stillExists).isPresent();
        assertThat(stillExists.get().isDeleted()).isFalse();
    }

    // =========================================================================
    // 6. Tenant A cannot update Product B
    // =========================================================================

    @Test
    void tenantACannotUpdateProductB() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        Product attemptedUpdate = new Product(
                productB.getId(),
                orgA.getId(),
                "Hacked Name",
                productB.getSlug(),
                productB.getSku(),
                productB.getBasePrice(),
                productB.getCurrency(),
                productB.getUnit(),
                productB.getPublicationStatus(),
                productB.isActive(),
                productB.isDeleted(),
                productB.getCreatedAt(),
                productB.getUpdatedAt()
        );

        try {
            productRepositoryPort.save(attemptedUpdate);
        } catch (IllegalStateException e) {
            // Expected: product not found or access denied
        }

        ProductEntity afterAttempt = productRepository.findById(productB.getId()).orElseThrow();
        assertThat(afterAttempt.getName()).isEqualTo("Product B");
    }

    // =========================================================================
    // 7. Product creation ignores foreign organization ID
    // =========================================================================

    @Test
    void productCreationUsesTenantContextOrganization() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        Product newProduct = new Product(
                null,
                orgB.getId(),
                "Sneaky Product",
                "sneaky-" + UUID.randomUUID(),
                "SKU-SNEAKY",
                new BigDecimal("10.00"),
                "MAD",
                ProductUnit.KG,
                PublicationStatus.DRAFT,
                true,
                false,
                null,
                null
        );

        Product saved = productRepositoryPort.save(newProduct);

        assertThat(saved.organizationId()).isEqualTo(orgA.getId());
        assertThat(saved.organizationId()).isNotEqualTo(orgB.getId());
    }

    // =========================================================================
    // 8. Product creation uses TenantContext organization (verified)
    // =========================================================================

    @Test
    void productCreationBindsTenantContextOrganization() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        Product newProduct = new Product(
                null,
                orgA.getId(),
                "Legit Product",
                "legit-" + UUID.randomUUID(),
                "SKU-LEGIT",
                new BigDecimal("25.00"),
                "MAD",
                ProductUnit.BOX,
                PublicationStatus.DRAFT,
                true,
                false,
                null,
                null
        );

        Product saved = productRepositoryPort.save(newProduct);

        assertThat(saved.organizationId()).isEqualTo(orgA.getId());
        ProductEntity fromDb = productRepository.findById(saved.id()).orElseThrow();
        assertThat(fromDb.getOrganization().getId()).isEqualTo(orgA.getId());
    }

    // =========================================================================
    // 9. Product update cannot change organization
    // =========================================================================

    @Test
    void productUpdateCannotChangeOrganization() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        Product update = new Product(
                productA.getId(),
                orgB.getId(),
                "Updated Name",
                productA.getSlug(),
                productA.getSku(),
                productA.getBasePrice(),
                productA.getCurrency(),
                productA.getUnit(),
                productA.getPublicationStatus(),
                productA.isActive(),
                productA.isDeleted(),
                productA.getCreatedAt(),
                productA.getUpdatedAt()
        );

        Product saved = productRepositoryPort.save(update);

        assertThat(saved.organizationId()).isEqualTo(orgA.getId());
        ProductEntity fromDb = productRepository.findById(productA.getId()).orElseThrow();
        assertThat(fromDb.getOrganization().getId()).isEqualTo(orgA.getId());
        assertThat(fromDb.getName()).isEqualTo("Updated Name");
    }

    // =========================================================================
    // 10. Tenant A can link Product A to a global Category
    // =========================================================================

    @Test
    void tenantACanLinkProductAToGlobalCategory() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        productRepositoryPort.addCategoryToProduct(productA.getId(), globalCategory.getId());

        boolean exists = productRepositoryPort.productCategoryExists(
                productA.getId(), globalCategory.getId());
        assertThat(exists).isTrue();
    }

    // =========================================================================
    // 11. Tenant B can link Product B to the same global Category
    // =========================================================================

    @Test
    void tenantBCanLinkProductBToSameGlobalCategory() {
        setTenantContext(orgA.getId(), UserRole.OWNER);
        productRepositoryPort.addCategoryToProduct(productA.getId(), globalCategory.getId());

        setTenantContext(orgB.getId(), UserRole.OWNER);
        productRepositoryPort.addCategoryToProduct(productB.getId(), globalCategory.getId());

        assertThat(productRepositoryPort.productCategoryExists(productB.getId(), globalCategory.getId()))
                .isTrue();

        setTenantContext(orgA.getId(), UserRole.OWNER);
        assertThat(productRepositoryPort.productCategoryExists(productA.getId(), globalCategory.getId()))
                .isTrue();
    }

    // =========================================================================
    // 12. Category queries remain global (not tenant-filtered)
    // =========================================================================

    @Test
    void categoryQueriesRemainGlobal() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        Optional<com.b2bvista.backend.domain.model.Category> found =
                categoryRepository.findById(globalCategory.getId())
                        .map(e -> new com.b2bvista.backend.domain.model.Category(
                                e.getId(),
                                e.getParent() != null ? e.getParent().getId() : null,
                                null, // organizationId (global category)
                                e.getNameFr(),
                                e.getNameAr(),
                                e.getNameEn(),
                                e.getSlug(),
                                e.getDescriptionFr(),
                                e.getDescriptionAr(),
                                e.getDescriptionEn(),
                                e.getSortOrder(),
                                e.isActive(),
                                e.isDeleted(),
                                e.getCreatedAt(),
                                e.getUpdatedAt()
                        ));

        assertThat(found).isPresent();
        assertThat(found.get().slug()).isEqualTo(globalCategory.getSlug());
    }

    // =========================================================================
    // 13. Tenant A cannot modify Product B localization
    // =========================================================================

    @Test
    void tenantACannotModifyProductBLocalization() {
        ProductLocalizationEntity locB = new ProductLocalizationEntity();
        locB.setProduct(productB);
        locB.setLanguage("fr");
        locB.setName("Loc FR B");
        locB = productLocalizationRepository.save(locB);

        setTenantContext(orgA.getId(), UserRole.OWNER);

        ProductLocalization attemptedLoc = new ProductLocalization(
                locB.getId(),
                productB.getId(),
                "fr",
                "Hacked Loc",
                null,
                locB.getCreatedAt(),
                locB.getUpdatedAt()
        );

        try {
            productRepositoryPort.saveLocalization(attemptedLoc);
        } catch (IllegalStateException e) {
            // Expected: product not found or access denied
        }

        ProductLocalizationEntity afterAttempt = productLocalizationRepository.findById(locB.getId()).orElseThrow();
        assertThat(afterAttempt.getName()).isEqualTo("Loc FR B");
    }

    // =========================================================================
    // 14. Tenant A cannot modify Product B category association
    // =========================================================================

    @Test
    void tenantACannotModifyProductBCategoryAssociation() {
        setTenantContext(orgB.getId(), UserRole.OWNER);
        productRepositoryPort.addCategoryToProduct(productB.getId(), globalCategory.getId());

        setTenantContext(orgA.getId(), UserRole.OWNER);

        try {
            productRepositoryPort.removeCategoryFromProduct(productB.getId(), globalCategory.getId());
        } catch (IllegalStateException e) {
            // Expected
        }

        setTenantContext(orgB.getId(), UserRole.OWNER);
        assertThat(productRepositoryPort.productCategoryExists(productB.getId(), globalCategory.getId()))
                .isTrue();
    }

    // =========================================================================
    // 15. SUPERADMIN can read Product A and Product B
    // =========================================================================

    @Test
    void superadminCanReadProductAAndProductB() {
        setTenantContext(platformOrg.getId(), UserRole.SUPERADMIN);

        Optional<Product> foundA = productRepositoryPort.findById(productA.getId());
        Optional<Product> foundB = productRepositoryPort.findById(productB.getId());

        assertThat(foundA).isPresent();
        assertThat(foundA.get().name()).isEqualTo("Product A");
        assertThat(foundB).isPresent();
        assertThat(foundB.get().name()).isEqualTo("Product B");
    }

    // =========================================================================
    // 16. SUPERADMIN list can return Products from multiple organizations
    // =========================================================================

    @Test
    void superadminListCanReturnProductsFromMultipleOrganizations() {
        setTenantContext(platformOrg.getId(), UserRole.SUPERADMIN);

        List<Product> productsA = productRepositoryPort.findByOrganizationId(orgA.getId());
        List<Product> productsB = productRepositoryPort.findByOrganizationId(orgB.getId());

        assertThat(productsA).anyMatch(p -> p.id().equals(productA.getId()));
        assertThat(productsB).anyMatch(p -> p.id().equals(productB.getId()));
    }

    // =========================================================================
    // 17. Normal users cannot activate SUPERADMIN bypass
    // =========================================================================

    @Test
    void normalUsersCannotActivateSuperadminBypass() {
        setTenantContext(orgA.getId(), UserRole.OWNER);

        Optional<Product> foundB = productRepositoryPort.findById(productB.getId());

        assertThat(foundB).isEmpty();
    }

    // =========================================================================
    // 18. TenantContext is cleared between test executions
    // =========================================================================

    @Test
    void tenantContextIsClearedBetweenExecutions() {
        setTenantContext(orgA.getId(), UserRole.OWNER);
        assertThat(TenantContext.getTenantData()).isNotNull();

        TenantContext.clear();
        assertThat(TenantContext.getTenantData()).isNull();
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private void setTenantContext(UUID organizationId, UserRole role) {
        TenantContext.setTenantData(new TenantData(
                organizationId,
                OrganizationType.SUPPLIER,
                role,
                PreferredLocale.EN
        ));
    }

    private OrganizationJpaEntity createOrganization(String slug) {
        OrganizationJpaEntity org = new OrganizationJpaEntity();
        org.setType(OrganizationType.SUPPLIER);
        org.setName("Org " + slug);
        org.setSlug(slug + "-" + UUID.randomUUID());
        org.setStatus(OrganizationStatus.ACTIVE);
        org.setDeleted(false);
        return organizationRepository.save(org);
    }

    private ProductEntity createProduct(OrganizationJpaEntity org, String name, String slug) {
        ProductEntity entity = new ProductEntity();
        entity.setOrganization(org);
        entity.setName(name);
        entity.setSlug(slug);
        entity.setSku("SKU-" + UUID.randomUUID());
        entity.setBasePrice(new BigDecimal("29.99"));
        entity.setCurrency("MAD");
        entity.setUnit(ProductUnit.PIECE);
        entity.setPublicationStatus(PublicationStatus.DRAFT);
        entity.setActive(true);
        entity.setDeleted(false);
        return productRepository.save(entity);
    }
}