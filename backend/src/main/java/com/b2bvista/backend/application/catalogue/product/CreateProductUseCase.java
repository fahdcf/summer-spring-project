package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.application.catalogue.SlugGenerator;
import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CreateProductUseCase {

    private final ProductRepositoryPort productRepositoryPort;
    private final ProductCategoryAssociationService productCategoryAssociationService;
    private final SlugGenerator slugGenerator;

    public CreateProductUseCase(
            ProductRepositoryPort productRepositoryPort,
            ProductCategoryAssociationService productCategoryAssociationService,
            SlugGenerator slugGenerator
    ) {
        this.productRepositoryPort = productRepositoryPort;
        this.productCategoryAssociationService = productCategoryAssociationService;
        this.slugGenerator = slugGenerator;
    }

    public ProductDetails execute(CreateProductCommand command) {
        TenantData tenant = requireTenant();
        validateCommand(command);

        ProductTranslationsCommand translations = command.translations();
        String canonicalTitle = canonicalTitle(translations);
        String slug = slugGenerator.generateUnique(
                canonicalTitle,
                productRepositoryPort::existsBySlug
        );

        Product product = new Product(
                null,
                tenant.organizationId(),
                canonicalTitle,
                slug,
                trim(command.sku()),
                command.basePrice(),
                trim(command.currency()),
                command.unit(),
                command.publicationStatus(),
                command.active(),
                false,
                null,
                null
        );

        Product saved = productRepositoryPort.save(product);
        upsertLocalizations(saved.id(), translations);
        productCategoryAssociationService.replaceCategories(saved.id(), command.categoryIds());
        return loadDetails(saved.id());
    }

    private void upsertLocalizations(UUID productId, ProductTranslationsCommand translations) {
        productRepositoryPort.saveLocalization(toLocalization(productId, "fr", translations.fr()));
        productRepositoryPort.saveLocalization(toLocalization(productId, "ar", translations.ar()));
        productRepositoryPort.saveLocalization(toLocalization(productId, "en", translations.en()));
    }

    private ProductDetails loadDetails(UUID productId) {
        Product product = productRepositoryPort.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        return new ProductDetails(
                product,
                productRepositoryPort.findLocalizationsByProductId(productId),
                productRepositoryPort.findCategoryIdsByProductId(productId),
                productCategoryAssociationService.findLocalizedCategories(productId)
        );
    }

    private ProductLocalization toLocalization(UUID productId, String language, ProductLocalizedTextCommand text) {
        return new ProductLocalization(
                null,
                productId,
                language,
                requireTitle(text.title(), language),
                trim(text.description()),
                null,
                null
        );
    }

    private void validateCommand(CreateProductCommand command) {
        requireNotBlank(command.translations().fr().title(), "French title");
        requireNotBlank(command.translations().ar().title(), "Arabic title");
        requireNotBlank(command.translations().en().title(), "English title");
        requireNotBlank(command.currency(), "Currency");
        if (command.basePrice() == null || command.basePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Base price must be greater than or equal to zero");
        }
        if (command.unit() == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Product unit is required");
        }
        if (command.publicationStatus() == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Publication status is required");
        }
        if (command.categoryIds() == null || command.categoryIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "At least one category is required");
        }
    }

    private TenantData requireTenant() {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tenant context is required");
        }
        return tenant;
    }

    private String canonicalTitle(ProductTranslationsCommand translations) {
        if (hasText(translations.en().title())) {
            return trim(translations.en().title());
        }
        if (hasText(translations.fr().title())) {
            return trim(translations.fr().title());
        }
        return trim(translations.ar().title());
    }

    private String requireTitle(String value, String language) {
        if (!hasText(value)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, language + " title must not be blank");
        }
        return trim(value);
    }

    private void requireNotBlank(String value, String fieldName) {
        if (!hasText(value)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, fieldName + " must not be blank");
        }
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

}
