package com.b2bvista.backend.catalogue.api.product;

import com.b2bvista.backend.application.catalogue.product.CreateProductCommand;
import com.b2bvista.backend.application.catalogue.product.ProductDetails;
import com.b2bvista.backend.application.catalogue.product.ProductLocalizedTextCommand;
import com.b2bvista.backend.application.catalogue.product.ProductPageResult;
import com.b2bvista.backend.application.catalogue.product.ProductTranslationsCommand;
import com.b2bvista.backend.application.catalogue.product.UpdateProductCommand;
import com.b2bvista.backend.catalogue.api.CategoryResponse;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.domain.model.ProductLocalization;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class ProductApiMapper {

    public record ProductWriteModel(
            Product product,
            List<ProductLocalization> localizations,
            List<UUID> categoryIds
    ) {}

    public ProductWriteModel toCreateModel(
            CreateProductRequest request,
            UUID organizationId,
            String slug
    ) {
        return new ProductWriteModel(
                toDomain(request, organizationId, slug, null),
                toLocalizationDomainList(request.translations(), null),
                normalizeCategoryIds(request.categoryIds())
        );
    }

    public CreateProductCommand toCreateCommand(CreateProductRequest request) {
        return new CreateProductCommand(
                toTranslationsCommand(request.translations()),
                request.sku(),
                request.basePrice(),
                request.currency(),
                request.unit(),
                request.publicationStatus(),
                request.active(),
                normalizeCategoryIds(request.categoryIds())
        );
    }

    public ProductWriteModel toUpdateModel(
            UUID productId,
            UpdateProductRequest request,
            UUID organizationId,
            String slug
    ) {
        return new ProductWriteModel(
                toDomain(request, organizationId, slug, productId),
                toLocalizationDomainList(request.translations(), productId),
                normalizeCategoryIds(request.categoryIds())
        );
    }

    public UpdateProductCommand toUpdateCommand(UUID productId, UpdateProductRequest request) {
        return new UpdateProductCommand(
                productId,
                toTranslationsCommand(request.translations()),
                request.sku(),
                request.basePrice(),
                request.currency(),
                request.unit(),
                request.publicationStatus(),
                request.active(),
                normalizeCategoryIds(request.categoryIds())
        );
    }

    public ProductResponse toResponse(
            Product product,
            List<ProductLocalization> localizations,
            List<UUID> categoryIds,
            List<Category> categories
    ) {
        return new ProductResponse(
                product.id(),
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
                product.imageUrl(),
                toTranslationsResponse(localizations),
                normalizeCategoryIds(categoryIds),
                toCategoryResponses(categories),
                product.createdAt(),
                product.updatedAt()
        );
    }

    public ProductResponse toResponse(
            Product product,
            List<ProductLocalization> localizations,
            List<UUID> categoryIds
    ) {
        return toResponse(product, localizations, categoryIds, List.of());
    }

    public ProductResponse toResponse(ProductDetails details) {
        return toResponse(details.product(), details.localizations(), details.categoryIds(), details.categories());
    }

    public ProductPageResponse toPageResponse(ProductPageResult result) {
        return new ProductPageResponse(
                result.items().stream().map(this::toResponse).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages(),
                result.hasNext(),
                result.hasPrevious()
        );
    }

    public ProductResponse toResponse(ProductWriteModel writeModel) {
        return toResponse(
                writeModel.product(),
                writeModel.localizations(),
                writeModel.categoryIds()
        );
    }

    public ProductTranslationsResponse toTranslationsResponse(List<ProductLocalization> localizations) {
        Map<String, ProductLocalizedTextResponse> byLanguage = new LinkedHashMap<>();
        for (ProductLocalization localization : localizations) {
            byLanguage.put(
                    localization.language(),
                    new ProductLocalizedTextResponse(
                            localization.name(),
                            localization.description()
                    )
            );
        }

        ProductLocalizedTextResponse french = byLanguage.get("fr");
        if (french == null) {
            french = fallbackLocalizedText(localizations);
        }

        ProductLocalizedTextResponse arabic = byLanguage.getOrDefault("ar", french);
        ProductLocalizedTextResponse english = byLanguage.getOrDefault("en", french);

        return new ProductTranslationsResponse(french, arabic, english);
    }

    public List<ProductLocalization> toLocalizationDomainList(
            ProductTranslationsRequest translations,
            UUID productId
    ) {
        List<ProductLocalization> localizations = new ArrayList<>(3);
        localizations.add(toLocalizationDomain("fr", translations.fr(), productId));
        localizations.add(toLocalizationDomain("ar", translations.ar(), productId));
        localizations.add(toLocalizationDomain("en", translations.en(), productId));
        return localizations;
    }

    public ProductLocalizedTextResponse toLocalizationResponse(ProductLocalization localization) {
        return new ProductLocalizedTextResponse(localization.name(), localization.description());
    }

    private ProductTranslationsCommand toTranslationsCommand(ProductTranslationsRequest translations) {
        return new ProductTranslationsCommand(
                toLocalizedTextCommand(translations.fr()),
                toLocalizedTextCommand(translations.ar()),
                toLocalizedTextCommand(translations.en())
        );
    }

    private ProductLocalizedTextCommand toLocalizedTextCommand(ProductLocalizedTextRequest text) {
        return new ProductLocalizedTextCommand(text.title(), text.description());
    }

    private Product toDomain(
            CreateProductRequest request,
            UUID organizationId,
            String slug,
            UUID productId
    ) {
        return new Product(
                productId,
                organizationId,
                canonicalName(request.translations()),
                slug,
                request.sku(),
                request.basePrice(),
                request.currency(),
                request.unit(),
                request.publicationStatus(),
                request.active(),
                false,
                null,
                null
        );
    }

    private Product toDomain(
            UpdateProductRequest request,
            UUID organizationId,
            String slug,
            UUID productId
    ) {
        return new Product(
                productId,
                organizationId,
                canonicalName(request.translations()),
                slug,
                request.sku(),
                request.basePrice(),
                request.currency(),
                request.unit(),
                request.publicationStatus(),
                request.active(),
                false,
                null,
                null
        );
    }

    private ProductLocalization toLocalizationDomain(
            String language,
            ProductLocalizedTextRequest text,
            UUID productId
    ) {
        return new ProductLocalization(
                null,
                productId,
                language,
                text.title(),
                text.description(),
                null,
                null
        );
    }

    private ProductLocalizedTextResponse fallbackLocalizedText(List<ProductLocalization> localizations) {
        if (localizations.isEmpty()) {
            return new ProductLocalizedTextResponse(null, null);
        }

        ProductLocalization first = localizations.get(0);
        return new ProductLocalizedTextResponse(first.name(), first.description());
    }

    private String canonicalName(ProductTranslationsRequest translations) {
        if (hasText(translations.en().title())) {
            return translations.en().title();
        }
        if (hasText(translations.fr().title())) {
            return translations.fr().title();
        }
        return translations.ar().title();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private List<UUID> normalizeCategoryIds(List<UUID> categoryIds) {
        return categoryIds == null ? List.of() : List.copyOf(categoryIds);
    }

    private List<CategoryResponse> toCategoryResponses(List<Category> categories) {
        if (categories == null || categories.isEmpty()) {
            return List.of();
        }

        return categories.stream()
                .map(category -> new CategoryResponse(
                        category.id(),
                        category.nameFr(),
                        category.nameAr(),
                        category.nameEn(),
                        category.slug(),
                        category.descriptionFr(),
                        category.descriptionAr(),
                        category.descriptionEn(),
                        category.parentId(),
                        category.organizationId(),
                        category.active(),
                        category.sortOrder(),
                        category.createdAt(),
                        category.updatedAt()
                ))
                .toList();
    }
}