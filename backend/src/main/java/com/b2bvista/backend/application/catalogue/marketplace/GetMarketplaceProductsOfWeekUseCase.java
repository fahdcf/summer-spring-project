package com.b2bvista.backend.application.catalogue.marketplace;

import com.b2bvista.backend.application.port.out.MarketplaceRepositoryPort;
import com.b2bvista.backend.application.port.out.OrganizationRepositoryPort;
import com.b2bvista.backend.catalogue.api.marketplace.MarketplaceApiMapper;
import com.b2bvista.backend.catalogue.api.marketplace.MarketplaceProductsOfWeekResponse;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Use case: Get marketplace products of the week.
 * Returns max 8 PUBLISHED products updated/published within last 7 days, sorted by updated_at DESC.
 * No tenant filtering (ADR-002).
 */
@Service
@Transactional(readOnly = true)
public class GetMarketplaceProductsOfWeekUseCase {

    private final MarketplaceRepositoryPort marketplaceRepositoryPort;
    private final OrganizationRepositoryPort organizationRepositoryPort;
    private final MarketplaceApiMapper mapper;

    public GetMarketplaceProductsOfWeekUseCase(
            MarketplaceRepositoryPort marketplaceRepositoryPort,
            OrganizationRepositoryPort organizationRepositoryPort,
            MarketplaceApiMapper mapper
    ) {
        this.marketplaceRepositoryPort = marketplaceRepositoryPort;
        this.organizationRepositoryPort = organizationRepositoryPort;
        this.mapper = mapper;
    }

    public MarketplaceProductsOfWeekResponse execute(PreferredLocale preferredLocale) {
        // Fetch products of week (max 8)
        List<Product> products = marketplaceRepositoryPort.findProductsOfWeek();

        // Batch load localizations, categories, supplier names
        List<UUID> productIds = products.stream().map(Product::id).collect(Collectors.toList());
        Map<UUID, List<ProductLocalization>> localizations = batchLoadLocalizations(productIds);
        Map<UUID, List<UUID>> categoryIds = batchLoadCategories(productIds);
        Map<UUID, String> supplierNames = batchLoadSupplierNames(
                products.stream().map(Product::organizationId).distinct().collect(Collectors.toList())
        );

        return mapper.toProductsOfWeekResponse(products, supplierNames, localizations, categoryIds, preferredLocale);
    }

    private Map<UUID, List<ProductLocalization>> batchLoadLocalizations(List<UUID> productIds) {
        return productIds.stream()
                .collect(Collectors.toMap(
                        id -> id,
                        marketplaceRepositoryPort::findLocalizationsByProductId
                ));
    }

    private Map<UUID, List<UUID>> batchLoadCategories(List<UUID> productIds) {
        return productIds.stream()
                .collect(Collectors.toMap(
                        id -> id,
                        marketplaceRepositoryPort::findCategoryIdsByProductId
                ));
    }

    private Map<UUID, String> batchLoadSupplierNames(List<UUID> organizationIds) {
        return organizationIds.stream()
                .collect(Collectors.toMap(
                        id -> id,
                        id -> organizationRepositoryPort.findById(id)
                                .map(org -> org.name())
                                .orElse("Unknown Supplier")
                ));
    }
}
