package com.b2bvista.backend.application.catalogue.marketplace;

import com.b2bvista.backend.application.port.out.MarketplaceRepositoryPort;
import com.b2bvista.backend.application.port.out.OrganizationRepositoryPort;
import com.b2bvista.backend.catalogue.api.marketplace.MarketplaceApiMapper;
import com.b2bvista.backend.catalogue.api.marketplace.MarketplaceProductsPageResponse;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Use case: List marketplace products (paginated, 16 per page).
 * No tenant filtering (ADR-002). Products shown: PUBLISHED + is_active + !is_deleted
 */
@Service
@Transactional(readOnly = true)
public class ListMarketplaceProductsUseCase {

    private final MarketplaceRepositoryPort marketplaceRepositoryPort;
    private final OrganizationRepositoryPort organizationRepositoryPort;
    private final MarketplaceApiMapper mapper;

    public ListMarketplaceProductsUseCase(
            MarketplaceRepositoryPort marketplaceRepositoryPort,
            OrganizationRepositoryPort organizationRepositoryPort,
            MarketplaceApiMapper mapper
    ) {
        this.marketplaceRepositoryPort = marketplaceRepositoryPort;
        this.organizationRepositoryPort = organizationRepositoryPort;
        this.mapper = mapper;
    }

    public MarketplaceProductsPageResponse execute(int page, int size, PreferredLocale preferredLocale, UUID supplierId) {
        // Fetch paginated products
        Page<Product> products = supplierId == null
                ? marketplaceRepositoryPort.findPublishedProducts(PageRequest.of(Math.max(page, 0), Math.max(size, 1)))
                : marketplaceRepositoryPort.findPublishedProducts(
                        PageRequest.of(Math.max(page, 0), Math.max(size, 1)),
                        supplierId
                );

        // Batch load localizations, categories, supplier names
        List<UUID> productIds = products.getContent().stream().map(Product::id).collect(Collectors.toList());
        Map<UUID, List<ProductLocalization>> localizations = batchLoadLocalizations(productIds);
        Map<UUID, List<UUID>> categoryIds = batchLoadCategories(productIds);
        Map<UUID, String> supplierNames = batchLoadSupplierNames(
                products.getContent().stream().map(Product::organizationId).distinct().collect(Collectors.toList())
        );

        return mapper.toPageResponse(products, supplierNames, localizations, categoryIds, preferredLocale);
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
