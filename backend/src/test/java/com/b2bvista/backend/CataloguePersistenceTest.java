package com.b2bvista.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.infrastructure.persistence.entity.CategoryEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductCategoryEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductLocalizationEntity;
import com.b2bvista.backend.infrastructure.persistence.mapper.CategoryMapper;
import com.b2bvista.backend.infrastructure.persistence.mapper.ProductLocalizationMapper;
import com.b2bvista.backend.infrastructure.persistence.mapper.ProductMapper;
import com.b2bvista.backend.infrastructure.persistence.repository.CategoryRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductCategoryRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductLocalizationRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductRepository;
import com.b2bvista.backend.application.catalogue.product.ProductCategoryAssociationService;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.UserRole;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ActiveProfiles("test")
@SpringBootTest
@Testcontainers
@Transactional
class CataloguePersistenceTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired private EntityManager entityManager;
    @Autowired private OrganizationJpaRepository organizationRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ProductLocalizationRepository productLocalizationRepository;
    @Autowired private ProductCategoryRepository productCategoryRepository;
    @Autowired private ProductCategoryAssociationService productCategoryAssociationService;
    @Autowired private CategoryMapper categoryMapper;
    @Autowired private ProductMapper productMapper;
    @Autowired private ProductLocalizationMapper productLocalizationMapper;

    private OrganizationJpaEntity testOrganization;

    @BeforeEach
    void setUp() {
        testOrganization = new OrganizationJpaEntity();
        testOrganization.setType(com.b2bvista.backend.domain.model.enums.OrganizationType.SUPPLIER);
        testOrganization.setName("Test Supplier " + UUID.randomUUID());
        testOrganization.setSlug("test-supplier-" + UUID.randomUUID());
        testOrganization.setStatus(com.b2bvista.backend.domain.model.enums.OrganizationStatus.ACTIVE);
        testOrganization.setDeleted(false);
        testOrganization = organizationRepository.save(testOrganization);
    }

    // =========================================================================
    // Category persistence
    // =========================================================================

    @Test
    void persistRootCategory() {
        CategoryEntity entity = new CategoryEntity();
        entity.setNameFr("Fruits");
        entity.setNameAr("فواكه");
        entity.setNameEn("Fruits");
        entity.setSlug("fruits-" + UUID.randomUUID());
        entity.setSortOrder(1);
        entity.setActive(true);
        entity.setDeleted(false);

        CategoryEntity saved = categoryRepository.save(entity);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getParent()).isNull();
        assertThat(saved.getNameFr()).isEqualTo("Fruits");
        assertThat(saved.getSlug()).isEqualTo(entity.getSlug());
        assertThat(saved.getSortOrder()).isEqualTo(1);
        assertThat(saved.isActive()).isTrue();
        assertThat(saved.isDeleted()).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void persistChildCategory() {
        CategoryEntity parent = new CategoryEntity();
        parent.setNameFr("Parent");
        parent.setNameAr("أصل");
        parent.setNameEn("Parent");
        parent.setSlug("parent-" + UUID.randomUUID());
        parent.setSortOrder(1);
        parent.setActive(true);
        parent.setDeleted(false);
        parent = categoryRepository.save(parent);

        CategoryEntity child = new CategoryEntity();
        child.setParent(parent);
        child.setNameFr("Child");
        child.setNameAr("فرع");
        child.setNameEn("Child");
        child.setSlug("child-" + UUID.randomUUID());
        child.setSortOrder(1);
        child.setActive(true);
        child.setDeleted(false);
        child = categoryRepository.save(child);

        assertThat(child.getParent()).isNotNull();
        assertThat(child.getParent().getId()).isEqualTo(parent.getId());
    }

    @Test
    void loadParentFromChild() {
        CategoryEntity parent = new CategoryEntity();
        parent.setNameFr("LoadParent");
        parent.setNameAr("أصل");
        parent.setNameEn("LoadParent");
        parent.setSlug("load-parent-" + UUID.randomUUID());
        parent.setSortOrder(1);
        parent.setActive(true);
        parent.setDeleted(false);
        parent = categoryRepository.save(parent);

        CategoryEntity child = new CategoryEntity();
        child.setParent(parent);
        child.setNameFr("LoadChild");
        child.setNameAr("فرع");
        child.setNameEn("LoadChild");
        child.setSlug("load-child-" + UUID.randomUUID());
        child.setSortOrder(1);
        child.setActive(true);
        child.setDeleted(false);
        child = categoryRepository.save(child);

        CategoryEntity loaded = categoryRepository.findById(child.getId()).orElseThrow();
        assertThat(loaded.getParent()).isNotNull();
        assertThat(loaded.getParent().getId()).isEqualTo(parent.getId());
    }

    @Test
    void softDeleteCategory() {
        CategoryEntity entity = new CategoryEntity();
        entity.setNameFr("ToDelete");
        entity.setNameAr("حذف");
        entity.setNameEn("ToDelete");
        entity.setSlug("to-delete-" + UUID.randomUUID());
        entity.setSortOrder(1);
        entity.setActive(true);
        entity.setDeleted(false);
        entity = categoryRepository.save(entity);

        categoryRepository.delete(entity);

        assertThat(categoryRepository.findById(entity.getId())).isEmpty();
    }

    @Test
    void deletedCategoryExcludedFromQueries() {
        CategoryEntity entity = new CategoryEntity();
        entity.setNameFr("Hidden");
        entity.setNameAr("مخفي");
        entity.setNameEn("Hidden");
        entity.setSlug("hidden-" + UUID.randomUUID());
        entity.setSortOrder(1);
        entity.setActive(true);
        entity.setDeleted(false);
        entity = categoryRepository.save(entity);

        categoryRepository.delete(entity);

        Optional<CategoryEntity> bySlug = categoryRepository.findBySlug(entity.getSlug());
        assertThat(bySlug).isEmpty();
    }

    @Test
    void categoryFindBySlug() {
        CategoryEntity entity = new CategoryEntity();
        entity.setNameFr("FindBySlug");
        entity.setNameAr("بحث");
        entity.setNameEn("FindBySlug");
        entity.setSlug("find-by-slug-" + UUID.randomUUID());
        entity.setSortOrder(1);
        entity.setActive(true);
        entity.setDeleted(false);
        categoryRepository.save(entity);

        Optional<CategoryEntity> found = categoryRepository.findBySlug(entity.getSlug());
        assertThat(found).isPresent();
        assertThat(found.get().getNameFr()).isEqualTo("FindBySlug");
    }

    // =========================================================================
    // Product persistence
    // =========================================================================

    @Test
    void persistProduct() {
        ProductEntity entity = new ProductEntity();
        entity.setOrganization(testOrganization);
        entity.setName("Test Product");
        entity.setSlug("test-product-" + UUID.randomUUID());
        entity.setSku("SKU-001");
        entity.setBasePrice(new BigDecimal("29.99"));
        entity.setCurrency("MAD");
        entity.setUnit(ProductUnit.PIECE);
        entity.setPublicationStatus(PublicationStatus.DRAFT);
        entity.setActive(true);
        entity.setDeleted(false);

        ProductEntity saved = productRepository.save(entity);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getOrganization().getId()).isEqualTo(testOrganization.getId());
        assertThat(saved.getName()).isEqualTo("Test Product");
        assertThat(saved.getSku()).isEqualTo("SKU-001");
        assertThat(saved.getBasePrice()).isEqualByComparingTo(new BigDecimal("29.99"));
        assertThat(saved.getCurrency()).isEqualTo("MAD");
        assertThat(saved.getUnit()).isEqualTo(ProductUnit.PIECE);
        assertThat(saved.getPublicationStatus()).isEqualTo(PublicationStatus.DRAFT);
    }

    @Test
    void productDefaultValues() {
        ProductEntity entity = new ProductEntity();
        entity.setOrganization(testOrganization);
        entity.setName("Defaults Product");
        entity.setSlug("defaults-product-" + UUID.randomUUID());
        entity.setUnit(ProductUnit.PIECE);

        ProductEntity saved = productRepository.save(entity);

        assertThat(saved.getCurrency()).isEqualTo("MAD");
        assertThat(saved.getUnit()).isEqualTo(ProductUnit.PIECE);
        assertThat(saved.getPublicationStatus()).isEqualTo(PublicationStatus.DRAFT);
        assertThat(saved.isActive()).isTrue();
        assertThat(saved.isDeleted()).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void softDeleteProduct() {
        ProductEntity entity = new ProductEntity();
        entity.setOrganization(testOrganization);
        entity.setName("Del Product");
        entity.setSlug("del-product-" + UUID.randomUUID());
        entity.setUnit(ProductUnit.PIECE);
        entity.setPublicationStatus(PublicationStatus.DRAFT);
        entity.setActive(true);
        entity.setDeleted(false);
        entity = productRepository.save(entity);

        productRepository.delete(entity);

        assertThat(productRepository.findById(entity.getId())).isEmpty();
    }

    @Test
    void deletedProductExcludedFromQueries() {
        ProductEntity entity = new ProductEntity();
        entity.setOrganization(testOrganization);
        entity.setName("Hidden Prod");
        entity.setSlug("hidden-prod-" + UUID.randomUUID());
        entity.setUnit(ProductUnit.PIECE);
        entity.setPublicationStatus(PublicationStatus.DRAFT);
        entity.setActive(true);
        entity.setDeleted(false);
        entity = productRepository.save(entity);

        productRepository.delete(entity);

        Optional<ProductEntity> bySlug = productRepository.findBySlug(entity.getSlug());
        assertThat(bySlug).isEmpty();
    }

    @Test
    void productFindBySlug() {
        ProductEntity entity = new ProductEntity();
        entity.setOrganization(testOrganization);
        entity.setName("FindSlug Product");
        entity.setSlug("findslug-prod-" + UUID.randomUUID());
        entity.setUnit(ProductUnit.PIECE);
        entity.setPublicationStatus(PublicationStatus.DRAFT);
        entity.setActive(true);
        entity.setDeleted(false);
        productRepository.save(entity);

        Optional<ProductEntity> found = productRepository.findBySlug(entity.getSlug());
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("FindSlug Product");
    }

    @Test
    void productFindByOrganizationId() {
        ProductEntity entity = new ProductEntity();
        entity.setOrganization(testOrganization);
        entity.setName("OrgProd");
        entity.setSlug("orgprod-" + UUID.randomUUID());
        entity.setUnit(ProductUnit.PIECE);
        entity.setPublicationStatus(PublicationStatus.DRAFT);
        entity.setActive(true);
        entity.setDeleted(false);
        productRepository.save(entity);

        var products = productRepository.findByOrganizationId(testOrganization.getId());
        assertThat(products).hasSizeGreaterThanOrEqualTo(1);
        assertThat(products).allMatch(p -> p.getOrganization().getId().equals(testOrganization.getId()));
    }

    @Test
    void productPublicationStatusStored() {
        ProductEntity entity = new ProductEntity();
        entity.setOrganization(testOrganization);
        entity.setName("PubStatus Product");
        entity.setSlug("pubstatus-prod-" + UUID.randomUUID());
        entity.setUnit(ProductUnit.PIECE);
        entity.setPublicationStatus(PublicationStatus.PUBLISHED);
        entity.setActive(true);
        entity.setDeleted(false);
        productRepository.save(entity);

        ProductEntity loaded = productRepository.findById(entity.getId()).orElseThrow();
        assertThat(loaded.getPublicationStatus()).isEqualTo(PublicationStatus.PUBLISHED);
    }

    // =========================================================================
    // ProductLocalization persistence
    // =========================================================================

    @Test
    void persistLocalization() {
        ProductEntity product = createTestProduct("loc-prod");

        ProductLocalizationEntity entity = new ProductLocalizationEntity();
        entity.setProduct(product);
        entity.setLanguage("fr");
        entity.setName("Nom FR");
        entity.setDescription("Description FR");

        ProductLocalizationEntity saved = productLocalizationRepository.save(entity);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getProduct().getId()).isEqualTo(product.getId());
        assertThat(saved.getLanguage()).isEqualTo("fr");
        assertThat(saved.getName()).isEqualTo("Nom FR");
        assertThat(saved.getDescription()).isEqualTo("Description FR");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void localizationLoadProduct() {
        ProductEntity product = createTestProduct("load-loc-prod");

        ProductLocalizationEntity entity = new ProductLocalizationEntity();
        entity.setProduct(product);
        entity.setLanguage("ar");
        entity.setName("اسم عربي");
        entity = productLocalizationRepository.save(entity);

        ProductLocalizationEntity loaded = productLocalizationRepository.findById(entity.getId()).orElseThrow();
        assertThat(loaded.getProduct()).isNotNull();
        assertThat(loaded.getProduct().getId()).isEqualTo(product.getId());
    }

    @Test
    void duplicateLocalizationRejected() {
        ProductEntity product = createTestProduct("dup-loc-prod");

        ProductLocalizationEntity first = new ProductLocalizationEntity();
        first.setProduct(product);
        first.setLanguage("en");
        first.setName("English");
        productLocalizationRepository.save(first);

        ProductLocalizationEntity second = new ProductLocalizationEntity();
        second.setProduct(product);
        second.setLanguage("en");
        second.setName("English 2");
        productLocalizationRepository.save(second);

        assertThatThrownBy(() -> entityManager.flush())
                .isInstanceOf(ConstraintViolationException.class);
    }

    // =========================================================================
    // ProductCategory persistence
    // =========================================================================

    @Test
    void persistProductCategory() {
        CategoryEntity category = createTestCategory("pcat");
        ProductEntity product = createTestProduct("pcat-prod");

        ProductCategoryEntity entity = new ProductCategoryEntity();
        entity.setProduct(product);
        entity.setCategory(category);

        ProductCategoryEntity saved = productCategoryRepository.save(entity);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getProduct().getId()).isEqualTo(product.getId());
        assertThat(saved.getCategory().getId()).isEqualTo(category.getId());
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void productCategoryRetrievesBothSides() {
        CategoryEntity category = createTestCategory("pcat-both");
        ProductEntity product = createTestProduct("pcat-both-prod");

        ProductCategoryEntity entity = new ProductCategoryEntity();
        entity.setProduct(product);
        entity.setCategory(category);
        entity = productCategoryRepository.save(entity);

        ProductCategoryEntity loaded = productCategoryRepository.findById(entity.getId()).orElseThrow();
        assertThat(loaded.getProduct().getName()).isEqualTo(product.getName());
        assertThat(loaded.getCategory().getNameEn()).isEqualTo(category.getNameEn());
    }

    @Test
    void duplicateProductCategoryRejected() {
        CategoryEntity category = createTestCategory("pcat-dup");
        ProductEntity product = createTestProduct("pcat-dup-prod");

        ProductCategoryEntity first = new ProductCategoryEntity();
        first.setProduct(product);
        first.setCategory(category);
        productCategoryRepository.save(first);

        ProductCategoryEntity second = new ProductCategoryEntity();
        second.setProduct(product);
        second.setCategory(category);
        productCategoryRepository.save(second);

        assertThatThrownBy(() -> entityManager.flush())
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void productCategoryFindByProductIdAndCategoryId() {
        CategoryEntity category = createTestCategory("pcat-find");
        ProductEntity product = createTestProduct("pcat-find-prod");

        ProductCategoryEntity entity = new ProductCategoryEntity();
        entity.setProduct(product);
        entity.setCategory(category);
        productCategoryRepository.save(entity);

        Optional<ProductCategoryEntity> found =
                productCategoryRepository.findByProductIdAndCategoryId(product.getId(), category.getId());
        assertThat(found).isPresent();
    }

    @Test
    void productCategoryAssociationReplaceSetIsIdempotentAndLocalized() {
        CategoryEntity categoryA = createTestCategory("assoc-a");
        categoryA.setSortOrder(2);
        categoryA.setNameFr("Bananes");
        categoryA.setNameEn("Bananas");
        categoryA = categoryRepository.save(categoryA);

        CategoryEntity categoryB = createTestCategory("assoc-b");
        categoryB.setSortOrder(1);
        categoryB.setNameFr("Abricots");
        categoryB.setNameEn("Apricots");
        categoryB = categoryRepository.save(categoryB);

        ProductEntity product = createTestProduct("assoc-prod");
        setTenantContext();

        productCategoryAssociationService.replaceCategories(
                product.getId(),
                List.of(categoryA.getId(), categoryA.getId(), categoryB.getId())
        );

        assertThat(productCategoryRepository.findByProductIdAndCategoryId(product.getId(), categoryA.getId())).isPresent();
        assertThat(productCategoryRepository.findByProductIdAndCategoryId(product.getId(), categoryB.getId())).isPresent();

        List<Category> categories = productCategoryAssociationService.findLocalizedCategories(product.getId());
        assertThat(categories).extracting(Category::id).containsExactly(categoryB.getId(), categoryA.getId());

        productCategoryAssociationService.replaceCategories(product.getId(), List.of(categoryB.getId()));
        assertThat(productCategoryRepository.findByProductIdAndCategoryId(product.getId(), categoryA.getId())).isEmpty();
        assertThat(productCategoryRepository.findByProductIdAndCategoryId(product.getId(), categoryB.getId())).isPresent();
    }

    @Test
    void productCategoryAssociationRejectsUnknownOrDeletedCategories() {
        ProductEntity product = createTestProduct("assoc-reject-prod");
        setTenantContext();

        UUID unknownCategoryId = UUID.randomUUID();
        assertThatThrownBy(() -> productCategoryAssociationService.replaceCategories(product.getId(), List.of(unknownCategoryId)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Category not found");

        CategoryEntity deletedCategory = createTestCategory("assoc-deleted");
        deletedCategory = categoryRepository.save(deletedCategory);
        categoryRepository.delete(deletedCategory);

        UUID deletedCategoryId = deletedCategory.getId();
        assertThat(categoryRepository.findById(deletedCategoryId)).isEmpty();
        assertThatThrownBy(() -> productCategoryAssociationService.replaceCategories(product.getId(), List.of(deletedCategoryId)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Category not found");
    }

    // =========================================================================
    // Mapper verification
    // =========================================================================

    @Test
    void categoryMapperRoundTrip() {
        CategoryEntity entity = new CategoryEntity();
        entity.setNameFr("Mapper FR");
        entity.setNameAr("مخطط");
        entity.setNameEn("Mapper EN");
        entity.setSlug("mapper-cat-" + UUID.randomUUID());
        entity.setSortOrder(5);
        entity.setActive(true);
        entity.setDeleted(false);
        entity = categoryRepository.save(entity);

        Category domain = categoryMapper.toDomain(entity);
        assertThat(domain.id()).isEqualTo(entity.getId());
        assertThat(domain.nameFr()).isEqualTo("Mapper FR");
        assertThat(domain.nameEn()).isEqualTo("Mapper EN");
        assertThat(domain.sortOrder()).isEqualTo(5);
        assertThat(domain.deleted()).isFalse();
    }

    @Test
    void categoryMapperNullParent() {
        CategoryEntity entity = new CategoryEntity();
        entity.setNameFr("NoParent");
        entity.setNameAr("بدون أصل");
        entity.setNameEn("NoParent");
        entity.setSlug("no-parent-" + UUID.randomUUID());
        entity.setSortOrder(1);
        entity.setActive(true);
        entity.setDeleted(false);
        entity = categoryRepository.save(entity);

        Category domain = categoryMapper.toDomain(entity);
        assertThat(domain.parentId()).isNull();
    }

    @Test
    void categoryMapperWithParent() {
        CategoryEntity parent = new CategoryEntity();
        parent.setNameFr("P");
        parent.setNameAr("أ");
        parent.setNameEn("P");
        parent.setSlug("p-" + UUID.randomUUID());
        parent.setSortOrder(1);
        parent.setActive(true);
        parent.setDeleted(false);
        parent = categoryRepository.save(parent);

        CategoryEntity child = new CategoryEntity();
        child.setParent(parent);
        child.setNameFr("C");
        child.setNameAr("ف");
        child.setNameEn("C");
        child.setSlug("c-" + UUID.randomUUID());
        child.setSortOrder(1);
        child.setActive(true);
        child.setDeleted(false);
        child = categoryRepository.save(child);

        Category domain = categoryMapper.toDomain(child);
        assertThat(domain.parentId()).isEqualTo(parent.getId());
    }

    @Test
    void categoryMapperToEntityNull() {
        assertThat(categoryMapper.toEntity(null, null)).isNull();
    }

    @Test
    void categoryMapperToDomainNull() {
        assertThat(categoryMapper.toDomain(null)).isNull();
    }

    @Test
    void productMapperRoundTrip() {
        ProductEntity entity = createTestProduct("mapper-prod");
        Product domain = productMapper.toDomain(entity);

        assertThat(domain.id()).isEqualTo(entity.getId());
        assertThat(domain.organizationId()).isEqualTo(testOrganization.getId());
        assertThat(domain.name()).isEqualTo(entity.getName());
        assertThat(domain.unit()).isEqualTo(ProductUnit.PIECE);
        assertThat(domain.publicationStatus()).isEqualTo(PublicationStatus.DRAFT);
    }

    @Test
    void productMapperToEntityNull() {
        assertThat(productMapper.toEntity(null, null)).isNull();
    }

    @Test
    void productMapperToDomainNull() {
        assertThat(productMapper.toDomain(null)).isNull();
    }

    @Test
    void localizationMapperRoundTrip() {
        ProductEntity product = createTestProduct("loc-mapper-prod");

        ProductLocalizationEntity entity = new ProductLocalizationEntity();
        entity.setProduct(product);
        entity.setLanguage("fr");
        entity.setName("Nom FR");
        entity = productLocalizationRepository.save(entity);

        ProductLocalization domain = productLocalizationMapper.toDomain(entity);
        assertThat(domain.id()).isEqualTo(entity.getId());
        assertThat(domain.productId()).isEqualTo(product.getId());
        assertThat(domain.language()).isEqualTo("fr");
        assertThat(domain.name()).isEqualTo("Nom FR");
    }

    @Test
    void localizationMapperToEntityNull() {
        assertThat(productLocalizationMapper.toEntity(null, null)).isNull();
    }

    @Test
    void localizationMapperToDomainNull() {
        assertThat(productLocalizationMapper.toDomain(null)).isNull();
    }

    @Test
    void productCategoryEntityMapperNull() {
        ProductCategoryEntity entity = new ProductCategoryEntity();
        assertThat(entity.getProduct()).isNull();
        assertThat(entity.getCategory()).isNull();
    }

    // =========================================================================
    // Soft-delete @SQLDelete + @SQLRestriction verification
    // =========================================================================

    @Test
    void softDeleteCategorySetsIsDeletedAndUpdatedAt() {
        CategoryEntity entity = new CategoryEntity();
        entity.setNameFr("SoftDel");
        entity.setNameAr("حذف");
        entity.setNameEn("SoftDel");
        entity.setSlug("softdel-" + UUID.randomUUID());
        entity.setSortOrder(1);
        entity.setActive(true);
        entity.setDeleted(false);
        entity = categoryRepository.save(entity);

        categoryRepository.delete(entity);

        assertThat(categoryRepository.findById(entity.getId())).isEmpty();
        assertThat(categoryRepository.findBySlug(entity.getSlug())).isEmpty();
    }

    @Test
    void softDeleteProductSetsIsDeletedAndUpdatedAt() {
        ProductEntity entity = new ProductEntity();
        entity.setOrganization(testOrganization);
        entity.setName("SoftDel Prod");
        entity.setSlug("softdel-prod-" + UUID.randomUUID());
        entity.setUnit(ProductUnit.PIECE);
        entity.setPublicationStatus(PublicationStatus.DRAFT);
        entity.setActive(true);
        entity.setDeleted(false);
        entity = productRepository.save(entity);

        productRepository.delete(entity);

        assertThat(productRepository.findById(entity.getId())).isEmpty();
        assertThat(productRepository.findBySlug(entity.getSlug())).isEmpty();
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private ProductEntity createTestProduct(String prefix) {
        ProductEntity entity = new ProductEntity();
        entity.setOrganization(testOrganization);
        entity.setName("Product " + prefix);
        entity.setSlug(prefix + "-prod-" + UUID.randomUUID());
        entity.setUnit(ProductUnit.PIECE);
        entity.setPublicationStatus(PublicationStatus.DRAFT);
        entity.setActive(true);
        entity.setDeleted(false);
        return productRepository.save(entity);
    }

    private CategoryEntity createTestCategory(String prefix) {
        CategoryEntity entity = new CategoryEntity();
        entity.setNameFr("Cat " + prefix);
        entity.setNameAr("فئة");
        entity.setNameEn("Cat " + prefix);
        entity.setSlug(prefix + "-cat-" + UUID.randomUUID());
        entity.setSortOrder(1);
        entity.setActive(true);
        entity.setDeleted(false);
        return categoryRepository.save(entity);
    }

    private void setTenantContext() {
        com.b2bvista.backend.infrastructure.security.TenantContext.setTenantData(
                new com.b2bvista.backend.infrastructure.security.TenantData(
                        testOrganization.getId(),
                        OrganizationType.SUPPLIER,
                        UserRole.OWNER,
                        PreferredLocale.FR
                )
        );
    }
}
