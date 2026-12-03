package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ListProductsUseCase {

    private static final String DEFAULT_SORT = "updatedAt,desc";

    private final ProductRepositoryPort productRepositoryPort;
    private final ProductCategoryAssociationService productCategoryAssociationService;

    public ListProductsUseCase(
            ProductRepositoryPort productRepositoryPort,
            ProductCategoryAssociationService productCategoryAssociationService
    ) {
        this.productRepositoryPort = productRepositoryPort;
        this.productCategoryAssociationService = productCategoryAssociationService;
    }

    public ProductPageResult execute(ProductListQuery query) {
        TenantData tenant = requireTenant();

        int page = Math.max(query.page(), 0);
        int size = Math.max(query.size(), 1);
        PreferredLocale locale = tenant.preferredLocaleOrDefault();

        List<ProductProjection> projections = productRepositoryPort.findByOrganizationId(tenant.organizationId())
                .stream()
                .map(product -> toProjection(product, locale))
                .filter(projection -> matchesPublicationStatus(projection.product(), query.publicationStatus()))
                .filter(projection -> matchesSearch(projection.searchableTitle(), query.search()))
                .sorted(comparatorFor(query.sort(), locale))
                .toList();

        long totalElements = projections.size();
        int totalPages = size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        int fromIndex = Math.min(page * size, projections.size());
        int toIndex = Math.min(fromIndex + size, projections.size());

        List<ProductDetails> items = projections.subList(fromIndex, toIndex)
                .stream()
                .map(ProductProjection::details)
                .toList();

        return new ProductPageResult(
                items,
                page,
                size,
                totalElements,
                totalPages,
                page + 1 < totalPages,
                page > 0 && totalElements > 0
        );
    }

    private TenantData requireTenant() {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tenant context is required");
        }
        return tenant;
    }

    private ProductProjection toProjection(Product product, PreferredLocale locale) {
        List<ProductLocalization> localizations = productRepositoryPort.findLocalizationsByProductId(product.id());
        List<UUID> categoryIds = productRepositoryPort.findCategoryIdsByProductId(product.id());
        ProductDetails details = new ProductDetails(
                product,
                localizations,
                categoryIds,
                productCategoryAssociationService.findLocalizedCategories(product.id())
        );
        return new ProductProjection(details, searchableTitle(localizations, locale));
    }

    private boolean matchesPublicationStatus(Product product, PublicationStatus publicationStatus) {
        return publicationStatus == null || product.publicationStatus() == publicationStatus;
    }

    private boolean matchesSearch(String searchableTitle, String search) {
        if (search == null || search.isBlank()) {
            return true;
        }

        String normalizedSearch = normalize(search);
        String normalizedTitle = normalize(searchableTitle);
        return normalizedTitle.contains(normalizedSearch);
    }

    private Comparator<ProductProjection> comparatorFor(String sort, PreferredLocale locale) {
        String effectiveSort = sort == null || sort.isBlank() ? DEFAULT_SORT : sort;
        String[] parts = effectiveSort.split(",", 2);
        String field = parts[0].trim();
        String direction = parts.length > 1 ? parts[1].trim().toLowerCase(Locale.ROOT) : "asc";

        Comparator<ProductProjection> comparator = switch (field) {
            case "name", "title" -> Comparator.comparing(ProductProjection::searchableTitle, String.CASE_INSENSITIVE_ORDER);
            case "slug" -> Comparator.comparing(projection -> safeText(projection.product().slug()), String.CASE_INSENSITIVE_ORDER);
            case "sku" -> Comparator.comparing(projection -> safeText(projection.product().sku()), String.CASE_INSENSITIVE_ORDER);
            case "basePrice" -> Comparator.comparing(
                    projection -> projection.product().basePrice(),
                    Comparator.nullsLast(Comparator.naturalOrder())
            );
            case "publicationStatus" -> Comparator.comparing(
                    projection -> projection.product().publicationStatus(),
                    Comparator.nullsLast(Comparator.naturalOrder())
            );
            case "createdAt" -> Comparator.comparing(
                    projection -> projection.product().createdAt(),
                    Comparator.nullsLast(Comparator.naturalOrder())
            );
            case "updatedAt" -> Comparator.comparing(
                    projection -> projection.product().updatedAt(),
                    Comparator.nullsLast(Comparator.naturalOrder())
            );
            default -> throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Unsupported sort field: " + field
            );
        };

        if ("desc".equals(direction)) {
            comparator = comparator.reversed();
        }

        return comparator.thenComparing(projection -> projection.product().id(), Comparator.nullsLast(Comparator.naturalOrder()));
    }

    private String searchableTitle(List<ProductLocalization> localizations, PreferredLocale locale) {
        String localized = titleForLanguage(localizations, locale.code());
        if (hasText(localized)) {
            return localized;
        }

        String french = titleForLanguage(localizations, "fr");
        if (hasText(french)) {
            return french;
        }

        return localizations.stream()
                .map(ProductLocalization::name)
                .filter(this::hasText)
                .findFirst()
                .orElse("");
    }

    private String titleForLanguage(List<ProductLocalization> localizations, String language) {
        return localizations.stream()
                .filter(localization -> language.equalsIgnoreCase(localization.language()))
                .map(ProductLocalization::name)
                .filter(this::hasText)
                .findFirst()
                .orElse("");
    }

    private String normalize(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return normalized.toLowerCase(Locale.ROOT).trim();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }

    private record ProductProjection(ProductDetails details, String searchableTitle) {
        private Product product() {
            return details.product();
        }
    }
}
