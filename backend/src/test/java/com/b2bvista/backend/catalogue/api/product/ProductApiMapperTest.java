package com.b2bvista.backend.catalogue.api.product;

import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductApiMapperTest {

    private final ProductApiMapper mapper = new ProductApiMapper();

    @Test
    void mapsCreateRequestToWriteModel() {
        UUID organizationId = UUID.randomUUID();
        CreateProductRequest request = new CreateProductRequest(
                new ProductTranslationsRequest(
                        new ProductLocalizedTextRequest("Titre FR", "Description FR"),
                        new ProductLocalizedTextRequest("Titre AR", "Description AR"),
                        new ProductLocalizedTextRequest("Title EN", "Description EN")
                ),
                "SKU-001",
                BigDecimal.valueOf(12.50),
                "MAD",
                ProductUnit.KG,
                PublicationStatus.DRAFT,
                true,
                List.of(UUID.randomUUID(), UUID.randomUUID())
        );

        ProductApiMapper.ProductWriteModel model =
                mapper.toCreateModel(request, organizationId, "title-en");

        assertThat(model.product().organizationId()).isEqualTo(organizationId);
        assertThat(model.product().name()).isEqualTo("Title EN");
        assertThat(model.product().slug()).isEqualTo("title-en");
        assertThat(model.product().sku()).isEqualTo("SKU-001");
        assertThat(model.product().unit()).isEqualTo(ProductUnit.KG);
        assertThat(model.localizations()).hasSize(3);
        assertThat(model.categoryIds()).hasSize(2);
    }

    @Test
    void mapsProductAndRelationsToResponse() {
        UUID productId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        Product product = new Product(
                productId,
                organizationId,
                "Title EN",
                "title-en",
                "SKU-001",
                BigDecimal.valueOf(19.99),
                "MAD",
                ProductUnit.BAG,
                PublicationStatus.PUBLISHED,
                true,
                false,
                OffsetDateTime.parse("2026-07-21T10:00:00Z"),
                OffsetDateTime.parse("2026-07-21T11:00:00Z")
        );

        List<ProductLocalization> localizations = List.of(
                new ProductLocalization(null, productId, "fr", "Titre FR", "Description FR", null, null),
                new ProductLocalization(null, productId, "ar", "Titre AR", "Description AR", null, null),
                new ProductLocalization(null, productId, "en", "Title EN", "Description EN", null, null)
        );

        ProductResponse response = mapper.toResponse(product, localizations, List.of(categoryId));

        assertThat(response.id()).isEqualTo(productId);
        assertThat(response.organizationId()).isEqualTo(organizationId);
        assertThat(response.unit()).isEqualTo(ProductUnit.BAG);
        assertThat(response.translations().fr().title()).isEqualTo("Titre FR");
        assertThat(response.translations().en().title()).isEqualTo("Title EN");
        assertThat(response.categoryIds()).containsExactly(categoryId);
    }

    @Test
    void fallsBackToFrenchWhenATranslationIsMissing() {
        Product product = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Title EN",
                "title-en",
                "SKU-001",
                BigDecimal.valueOf(19.99),
                "MAD",
                ProductUnit.PACK,
                PublicationStatus.DRAFT,
                true,
                false,
                null,
                null
        );

        List<ProductLocalization> localizations = List.of(
                new ProductLocalization(null, product.id(), "fr", "Titre FR", "Description FR", null, null)
        );

        ProductResponse response = mapper.toResponse(product, localizations, List.of());

        assertThat(response.translations().ar().title()).isEqualTo("Titre FR");
        assertThat(response.translations().en().title()).isEqualTo("Titre FR");
    }
}
