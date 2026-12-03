package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.application.catalogue.SlugGenerator;
import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductUseCasesTest {

    private static final UUID TENANT_ORG_ID = UUID.randomUUID();
    private static final UUID PRODUCT_ID = UUID.randomUUID();
    private static final UUID CATEGORY_A = UUID.randomUUID();
    private static final UUID CATEGORY_B = UUID.randomUUID();
    private static final UUID CATEGORY_C = UUID.randomUUID();

    @Mock
    private ProductRepositoryPort productRepositoryPort;

    @Mock
    private ProductCategoryAssociationService productCategoryAssociationService;

    private final SlugGenerator slugGenerator = new SlugGenerator();
    private CreateProductUseCase createUseCase;
    private UpdateProductUseCase updateUseCase;
    private GetProductUseCase getUseCase;
    private ListProductsUseCase listUseCase;

    @BeforeEach
    void setUp() {
        createUseCase = new CreateProductUseCase(productRepositoryPort, productCategoryAssociationService, slugGenerator);
        updateUseCase = new UpdateProductUseCase(productRepositoryPort, productCategoryAssociationService, slugGenerator);
        getUseCase = new GetProductUseCase(productRepositoryPort, productCategoryAssociationService);
        listUseCase = new ListProductsUseCase(productRepositoryPort, productCategoryAssociationService);

        TenantContext.setTenantData(new TenantData(
                TENANT_ORG_ID,
                OrganizationType.SUPPLIER,
                UserRole.OWNER,
                PreferredLocale.EN
        ));
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void createProductSetsDraftAndTenantOrganization() {
        CreateProductCommand command = new CreateProductCommand(
                translations(),
                "SKU-001",
                BigDecimal.valueOf(9.99),
                "MAD",
                ProductUnit.KG,
                List.of(CATEGORY_A, CATEGORY_A, CATEGORY_B)
        );

        when(productRepositoryPort.existsBySlug("fresh-produce")).thenReturn(false);
        when(productRepositoryPort.save(any())).thenAnswer(invocation -> withId(
                invocation.getArgument(0),
                PRODUCT_ID,
                OffsetDateTime.parse("2026-07-21T10:00:00Z"),
                OffsetDateTime.parse("2026-07-21T10:00:00Z")
        ));
        when(productRepositoryPort.findById(PRODUCT_ID)).thenReturn(Optional.of(savedProduct(PublicationStatus.DRAFT, true)));
        when(productRepositoryPort.findLocalizationsByProductId(PRODUCT_ID)).thenReturn(sampleLocalizations(PRODUCT_ID));
        when(productRepositoryPort.findCategoryIdsByProductId(PRODUCT_ID)).thenReturn(List.of(CATEGORY_A, CATEGORY_B));
        when(productCategoryAssociationService.findLocalizedCategories(PRODUCT_ID)).thenReturn(sampleCategories(CATEGORY_A, CATEGORY_B));

        ProductDetails details = createUseCase.execute(command);

        assertThat(details.product().organizationId()).isEqualTo(TENANT_ORG_ID);
        assertThat(details.product().publicationStatus()).isEqualTo(PublicationStatus.DRAFT);
        assertThat(details.product().unit()).isEqualTo(ProductUnit.KG);
        assertThat(details.localizations()).hasSize(3);
        assertThat(details.categoryIds()).containsExactly(CATEGORY_A, CATEGORY_B);
        assertThat(details.categories()).hasSize(2);

        verify(productRepositoryPort, times(3)).saveLocalization(any());
        verify(productCategoryAssociationService).replaceCategories(PRODUCT_ID, List.of(CATEGORY_A, CATEGORY_A, CATEGORY_B));
    }

    @Test
    void updateProductSynchronizesLocalizationsAndCategories() {
        UUID existingProductId = PRODUCT_ID;
        Product existing = new Product(
                existingProductId,
                TENANT_ORG_ID,
                "Old Name",
                "old-name",
                "SKU-OLD",
                BigDecimal.valueOf(5.50),
                "MAD",
                ProductUnit.PIECE,
                PublicationStatus.DRAFT,
                true,
                false,
                OffsetDateTime.parse("2026-07-20T10:00:00Z"),
                OffsetDateTime.parse("2026-07-20T11:00:00Z")
        );

        UpdateProductCommand command = new UpdateProductCommand(
                existingProductId,
                new ProductTranslationsCommand(
                        new ProductLocalizedTextCommand("Titre FR", "Desc FR"),
                        new ProductLocalizedTextCommand("Titre AR", "Desc AR"),
                        new ProductLocalizedTextCommand("Fresh Produce", "Desc EN")
                ),
                "SKU-002",
                BigDecimal.valueOf(12.00),
                "MAD",
                ProductUnit.BAG,
                PublicationStatus.PUBLISHED,
                false,
                List.of(CATEGORY_B, CATEGORY_C)
        );

        when(productRepositoryPort.findById(existingProductId)).thenReturn(
                Optional.of(existing),
                Optional.of(savedProduct(PublicationStatus.PUBLISHED, false, ProductUnit.BAG))
        );
        when(productRepositoryPort.existsBySlugAndIdNot("fresh-produce", existingProductId)).thenReturn(false);
        when(productRepositoryPort.save(any())).thenAnswer(invocation -> withId(
                invocation.getArgument(0),
                existingProductId,
                OffsetDateTime.parse("2026-07-21T10:00:00Z"),
                OffsetDateTime.parse("2026-07-21T11:00:00Z")
        ));
        when(productRepositoryPort.findCategoryIdsByProductId(existingProductId)).thenReturn(List.of(CATEGORY_B, CATEGORY_C));
        when(productRepositoryPort.findLocalizationsByProductId(existingProductId))
                .thenReturn(sampleLocalizations(existingProductId));
        when(productCategoryAssociationService.findLocalizedCategories(existingProductId)).thenReturn(sampleCategories(CATEGORY_B, CATEGORY_C));

        ProductDetails details = updateUseCase.execute(command);

        assertThat(details.product().slug()).isEqualTo("fresh-produce");
        assertThat(details.product().publicationStatus()).isEqualTo(PublicationStatus.PUBLISHED);
        assertThat(details.product().active()).isFalse();
        assertThat(details.product().unit()).isEqualTo(ProductUnit.BAG);
        assertThat(details.categoryIds()).containsExactly(CATEGORY_B, CATEGORY_C);
        assertThat(details.categories()).hasSize(2);
        verify(productRepositoryPort, times(3)).saveLocalization(any());
        verify(productCategoryAssociationService).replaceCategories(existingProductId, List.of(CATEGORY_B, CATEGORY_C));
    }

    @Test
    void getProductReturnsDetails() {
        Product product = savedProduct(PublicationStatus.DRAFT, true);

        when(productRepositoryPort.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(productRepositoryPort.findLocalizationsByProductId(PRODUCT_ID)).thenReturn(sampleLocalizations(PRODUCT_ID));
        when(productRepositoryPort.findCategoryIdsByProductId(PRODUCT_ID)).thenReturn(List.of(CATEGORY_A));
        when(productCategoryAssociationService.findLocalizedCategories(PRODUCT_ID)).thenReturn(sampleCategories(CATEGORY_A));

        ProductDetails details = getUseCase.execute(PRODUCT_ID);

        assertThat(details.product().id()).isEqualTo(PRODUCT_ID);
        assertThat(details.localizations()).hasSize(3);
        assertThat(details.categoryIds()).containsExactly(CATEGORY_A);
        assertThat(details.categories()).hasSize(1);
    }

    @Test
    void listProductsReturnsTenantProductsWithRelations() {
        Product product = savedProduct(PublicationStatus.DRAFT, true);

        when(productRepositoryPort.findByOrganizationId(TENANT_ORG_ID)).thenReturn(List.of(product));
        when(productRepositoryPort.findLocalizationsByProductId(PRODUCT_ID)).thenReturn(sampleLocalizations(PRODUCT_ID));
        when(productRepositoryPort.findCategoryIdsByProductId(PRODUCT_ID)).thenReturn(List.of(CATEGORY_A));

        ProductPageResult page = listUseCase.execute(new ProductListQuery(0, 20, "updatedAt,desc", null, null));

        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).product().organizationId()).isEqualTo(TENANT_ORG_ID);
        assertThat(page.items().get(0).categoryIds()).containsExactly(CATEGORY_A);
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.totalPages()).isEqualTo(1);
    }

    @Test
    void listProductsFiltersByStatusSearchAndPage() {
        Product published = new Product(
                PRODUCT_ID,
                TENANT_ORG_ID,
                "Fresh Produce",
                "fresh-produce",
                "SKU-001",
                BigDecimal.valueOf(9.99),
                "MAD",
                ProductUnit.KG,
                PublicationStatus.PUBLISHED,
                true,
                false,
                OffsetDateTime.parse("2026-07-21T10:00:00Z"),
                OffsetDateTime.parse("2026-07-21T10:00:00Z")
        );
        Product draft = new Product(
                UUID.randomUUID(),
                TENANT_ORG_ID,
                "Old Stock",
                "old-stock",
                "SKU-002",
                BigDecimal.valueOf(5.99),
                "MAD",
                ProductUnit.BAG,
                PublicationStatus.DRAFT,
                true,
                false,
                OffsetDateTime.parse("2026-07-20T10:00:00Z"),
                OffsetDateTime.parse("2026-07-20T10:00:00Z")
        );

        when(productRepositoryPort.findByOrganizationId(TENANT_ORG_ID)).thenReturn(List.of(draft, published));
        when(productRepositoryPort.findLocalizationsByProductId(draft.id())).thenReturn(List.of(
                new ProductLocalization(null, draft.id(), "fr", "Stock ancien", "Desc", null, null),
                new ProductLocalization(null, draft.id(), "en", "Old Stock", "Desc", null, null)
        ));
        when(productRepositoryPort.findLocalizationsByProductId(published.id())).thenReturn(List.of(
                new ProductLocalization(null, published.id(), "fr", "Produit frais", "Desc", null, null),
                new ProductLocalization(null, published.id(), "en", "Fresh Produce", "Desc", null, null)
        ));
        when(productRepositoryPort.findCategoryIdsByProductId(draft.id())).thenReturn(List.of(CATEGORY_A));
        when(productRepositoryPort.findCategoryIdsByProductId(published.id())).thenReturn(List.of(CATEGORY_B));
        when(productCategoryAssociationService.findLocalizedCategories(draft.id())).thenReturn(sampleCategories(CATEGORY_A));
        when(productCategoryAssociationService.findLocalizedCategories(published.id())).thenReturn(sampleCategories(CATEGORY_B));

        ProductPageResult page = listUseCase.execute(new ProductListQuery(0, 10, "name,asc", PublicationStatus.PUBLISHED, "fresh"));

        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).product().id()).isEqualTo(published.id());
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.totalPages()).isEqualTo(1);
        assertThat(page.items().get(0).categories()).hasSize(1);
    }

    @Test
    void getProductReturnsNotFoundWhenMissing() {
        when(productRepositoryPort.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> getUseCase.execute(PRODUCT_ID))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }

    private ProductTranslationsCommand translations() {
        return new ProductTranslationsCommand(
                new ProductLocalizedTextCommand("Titre FR", "Desc FR"),
                new ProductLocalizedTextCommand("Titre AR", "Desc AR"),
                new ProductLocalizedTextCommand("Fresh Produce", "Desc EN")
        );
    }

    private Product savedProduct(PublicationStatus publicationStatus, boolean active) {
        return savedProduct(publicationStatus, active, ProductUnit.KG);
    }

    private Product savedProduct(PublicationStatus publicationStatus, boolean active, ProductUnit unit) {
        return new Product(
                PRODUCT_ID,
                TENANT_ORG_ID,
                "Fresh Produce",
                "fresh-produce",
                "SKU-001",
                BigDecimal.valueOf(9.99),
                "MAD",
                unit,
                publicationStatus,
                active,
                false,
                OffsetDateTime.parse("2026-07-21T10:00:00Z"),
                OffsetDateTime.parse("2026-07-21T10:00:00Z")
        );
    }

    private Product withId(Product product, UUID id, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        return new Product(
                id,
                product.organizationId(),
                product.name(),
                product.slug(),
                product.sku(),
                product.basePrice(),
                product.currency(),
                product.unit(),
                product.publicationStatus(),
                product.active(),
                product.deleted(),
                createdAt,
                updatedAt
        );
    }

    private List<ProductLocalization> sampleLocalizations(UUID productId) {
        return List.of(
                new ProductLocalization(null, productId, "fr", "Titre FR", "Desc FR", null, null),
                new ProductLocalization(null, productId, "ar", "Titre AR", "Desc AR", null, null),
                new ProductLocalization(null, productId, "en", "Fresh Produce", "Desc EN", null, null)
        );
    }

    private List<Category> sampleCategories(UUID... ids) {
        return java.util.Arrays.stream(ids)
                .map(id -> new Category(
                        id,
                        null,
                        TENANT_ORG_ID,
                        "Nom FR " + id.toString().substring(0, 4),
                        "اسم " + id.toString().substring(0, 4),
                        "Name EN " + id.toString().substring(0, 4),
                        "slug-" + id.toString().substring(0, 4),
                        "Desc FR",
                        "Desc AR",
                        "Desc EN",
                        1,
                        true,
                        false,
                        OffsetDateTime.parse("2026-07-21T10:00:00Z"),
                        OffsetDateTime.parse("2026-07-21T10:00:00Z")
                ))
                .toList();
    }
}