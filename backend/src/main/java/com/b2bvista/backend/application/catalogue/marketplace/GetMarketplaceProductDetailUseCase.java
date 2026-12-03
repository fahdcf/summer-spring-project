package com.b2bvista.backend.application.catalogue.marketplace;

import com.b2bvista.backend.application.port.out.MarketplaceRepositoryPort;
import com.b2bvista.backend.application.port.out.OrganizationRepositoryPort;
import com.b2bvista.backend.catalogue.api.marketplace.MarketplaceApiMapper;
import com.b2bvista.backend.catalogue.api.marketplace.MarketplaceProductResponse;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * Use case: Get marketplace product detail.
 * Returns a single PUBLISHED product with all details.
 * No tenant filtering (ADR-002).
 */
@Service
@Transactional(readOnly = true)
public class GetMarketplaceProductDetailUseCase {

    private final MarketplaceRepositoryPort marketplaceRepositoryPort;
    private final OrganizationRepositoryPort organizationRepositoryPort;
    private final MarketplaceApiMapper mapper;

    public GetMarketplaceProductDetailUseCase(
            MarketplaceRepositoryPort marketplaceRepositoryPort,
            OrganizationRepositoryPort organizationRepositoryPort,
            MarketplaceApiMapper mapper
    ) {
        this.marketplaceRepositoryPort = marketplaceRepositoryPort;
        this.organizationRepositoryPort = organizationRepositoryPort;
        this.mapper = mapper;
    }

    public MarketplaceProductResponse execute(UUID productId, PreferredLocale preferredLocale) {
        Product product = marketplaceRepositoryPort.findPublishedProductById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        String supplierName = organizationRepositoryPort.findById(product.organizationId())
                .map(org -> org.name())
                .orElse("Unknown Supplier");

        List<ProductLocalization> localizations = marketplaceRepositoryPort.findLocalizationsByProductId(productId);
        List<UUID> categoryIds = marketplaceRepositoryPort.findCategoryIdsByProductId(productId);

        return new MarketplaceProductResponse(
                product.id(),
                product.organizationId(),
                supplierName,
                selectLocalizedTitle(localizations, preferredLocale),
                selectLocalizedDescription(localizations, preferredLocale),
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
        return localizations.stream()
                .filter(loc -> preferredLocale.code().equalsIgnoreCase(loc.language()))
                .map(ProductLocalization::name)
                .filter(n -> n != null && !n.isBlank())
                .findFirst()
                .orElseGet(() -> localizations.stream()
                        .filter(loc -> "fr".equalsIgnoreCase(loc.language()))
                        .map(ProductLocalization::name)
                        .filter(n -> n != null && !n.isBlank())
                        .findFirst()
                        .orElse("Untitled"));
    }

    private String selectLocalizedDescription(List<ProductLocalization> localizations, PreferredLocale preferredLocale) {
        return localizations.stream()
                .filter(loc -> preferredLocale.code().equalsIgnoreCase(loc.language()))
                .map(ProductLocalization::description)
                .filter(d -> d != null && !d.isBlank())
                .findFirst()
                .orElseGet(() -> localizations.stream()
                        .filter(loc -> "fr".equalsIgnoreCase(loc.language()))
                        .map(ProductLocalization::description)
                        .filter(d -> d != null && !d.isBlank())
                        .findFirst()
                        .orElse(null));
    }
}
