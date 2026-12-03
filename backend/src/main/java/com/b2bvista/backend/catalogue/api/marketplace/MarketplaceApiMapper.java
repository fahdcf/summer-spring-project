package com.b2bvista.backend.catalogue.api.marketplace;

import com.b2bvista.backend.application.port.out.OrganizationRepositoryPort;
import com.b2bvista.backend.domain.model.Organization;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Mapper for marketplace API responses.
 * Handles locale selection, supplier name resolution, and pagination.
 */
@Component
public class MarketplaceApiMapper {

    private final OrganizationRepositoryPort organizationRepositoryPort;

    public MarketplaceApiMapper(OrganizationRepositoryPort organizationRepositoryPort) {
        this.organizationRepositoryPort = organizationRepositoryPort;
    }

    public MarketplaceProductsPageResponse toPageResponse(
            Page<Product> products,
            Map<UUID, String> supplierNames,
            Map<UUID, List<ProductLocalization>> localizations,
            Map<UUID, List<UUID>> categoryIds,
            PreferredLocale preferredLocale
    ) {
        List<MarketplaceProductResponse> items = products.getContent()
                .stream()
                .map(product -> toProductResponse(
                        product,
                        supplierNames.get(product.organizationId()),
                        localizations.getOrDefault(product.id(), List.of()),
                        categoryIds.getOrDefault(product.id(), List.of()),
                        preferredLocale
                ))
                .collect(Collectors.toList());

        return new MarketplaceProductsPageResponse(
                items,
                products.getNumber(),
                products.getSize(),
                products.getTotalElements(),
                products.getTotalPages(),
                products.hasNext(),
                products.hasPrevious()
        );
    }

    public MarketplaceProductsOfWeekResponse toProductsOfWeekResponse(
            List<Product> products,
            Map<UUID, String> supplierNames,
            Map<UUID, List<ProductLocalization>> localizations,
            Map<UUID, List<UUID>> categoryIds,
            PreferredLocale preferredLocale
    ) {
        List<MarketplaceProductResponse> items = products
                .stream()
                .map(product -> toProductResponse(
                        product,
                        supplierNames.get(product.organizationId()),
                        localizations.getOrDefault(product.id(), List.of()),
                        categoryIds.getOrDefault(product.id(), List.of()),
                        preferredLocale
                ))
                .collect(Collectors.toList());

        return new MarketplaceProductsOfWeekResponse(items);
    }

    public MarketplacePopularSuppliersResponse toPopularSuppliersResponse(
            List<UUID> supplierIds,
            Map<UUID, String> supplierNames,
            Map<UUID, Integer> productCounts
    ) {
        List<MarketplaceSupplierResponse> items = supplierIds
                .stream()
                .map(supplierId -> new MarketplaceSupplierResponse(
                        supplierId,
                        supplierNames.get(supplierId),
                        productCounts.getOrDefault(supplierId, 0)
                ))
                .collect(Collectors.toList());

        return new MarketplacePopularSuppliersResponse(items);
    }

    private MarketplaceProductResponse toProductResponse(
            Product product,
            String supplierName,
            List<ProductLocalization> localizations,
            List<UUID> categoryIds,
            PreferredLocale preferredLocale
    ) {
        String title = selectLocalizedTitle(localizations, preferredLocale);
        String description = selectLocalizedDescription(localizations, preferredLocale);

        return new MarketplaceProductResponse(
                product.id(),
                product.organizationId(),
                supplierName != null ? supplierName : "Unknown Supplier",
                title,
                description,
                product.basePrice(),
                product.currency(),
                product.unit(),
                product.imageUrl(),
                categoryIds,
                product.updatedAt(),
                product.createdAt()
        );
    }

    private String selectLocalizedTitle(List<ProductLocalization> localizations, PreferredLocale preferredLocale) {
        // Try preferred locale
        Optional<String> title = localizations.stream()
                .filter(loc -> preferredLocale.code().equalsIgnoreCase(loc.language()))
                .map(ProductLocalization::name)
                .filter(n -> n != null && !n.isBlank())
                .findFirst();

        if (title.isPresent()) {
            return title.get();
        }

        // Fallback to FR
        title = localizations.stream()
                .filter(loc -> "fr".equalsIgnoreCase(loc.language()))
                .map(ProductLocalization::name)
                .filter(n -> n != null && !n.isBlank())
                .findFirst();

        if (title.isPresent()) {
            return title.get();
        }

        // Fallback to any available
        return localizations.stream()
                .map(ProductLocalization::name)
                .filter(n -> n != null && !n.isBlank())
                .findFirst()
                .orElse("Untitled");
    }

    private String selectLocalizedDescription(List<ProductLocalization> localizations, PreferredLocale preferredLocale) {
        // Try preferred locale
        Optional<String> description = localizations.stream()
                .filter(loc -> preferredLocale.code().equalsIgnoreCase(loc.language()))
                .map(ProductLocalization::description)
                .filter(d -> d != null && !d.isBlank())
                .findFirst();

        if (description.isPresent()) {
            return description.get();
        }

        // Fallback to FR
        description = localizations.stream()
                .filter(loc -> "fr".equalsIgnoreCase(loc.language()))
                .map(ProductLocalization::description)
                .filter(d -> d != null && !d.isBlank())
                .findFirst();

        return description.orElse(null);
    }
}
