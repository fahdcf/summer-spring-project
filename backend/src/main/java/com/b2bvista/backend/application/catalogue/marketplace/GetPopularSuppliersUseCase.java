package com.b2bvista.backend.application.catalogue.marketplace;

import com.b2bvista.backend.application.port.out.MarketplaceRepositoryPort;
import com.b2bvista.backend.application.port.out.OrganizationRepositoryPort;
import com.b2bvista.backend.catalogue.api.marketplace.MarketplaceApiMapper;
import com.b2bvista.backend.catalogue.api.marketplace.MarketplacePopularSuppliersResponse;
import com.b2bvista.backend.domain.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Use case: Get popular suppliers.
 * Returns max 6 suppliers (organizations) with the most PUBLISHED products.
 * No tenant filtering (ADR-002).
 */
@Service
@Transactional(readOnly = true)
public class GetPopularSuppliersUseCase {

    private final MarketplaceRepositoryPort marketplaceRepositoryPort;
    private final OrganizationRepositoryPort organizationRepositoryPort;
    private final MarketplaceApiMapper mapper;

    public GetPopularSuppliersUseCase(
            MarketplaceRepositoryPort marketplaceRepositoryPort,
            OrganizationRepositoryPort organizationRepositoryPort,
            MarketplaceApiMapper mapper
    ) {
        this.marketplaceRepositoryPort = marketplaceRepositoryPort;
        this.organizationRepositoryPort = organizationRepositoryPort;
        this.mapper = mapper;
    }

    public MarketplacePopularSuppliersResponse execute() {
        // Fetch max 6 popular supplier IDs
        List<UUID> supplierIds = marketplaceRepositoryPort.findPopularSupplierIds(6);

        // Batch load supplier names
        Map<UUID, String> supplierNames = batchLoadSupplierNames(supplierIds);

        // Count products per supplier
        Map<UUID, Integer> productCounts = batchLoadProductCounts(supplierIds);

        return mapper.toPopularSuppliersResponse(supplierIds, supplierNames, productCounts);
    }

    private Map<UUID, String> batchLoadSupplierNames(List<UUID> supplierIds) {
        return supplierIds.stream()
                .collect(Collectors.toMap(
                        id -> id,
                        id -> organizationRepositoryPort.findById(id)
                                .map(org -> org.name())
                                .orElse("Unknown Supplier")
                ));
    }

    private Map<UUID, Integer> batchLoadProductCounts(List<UUID> supplierIds) {
        Map<UUID, Integer> counts = new HashMap<>();
        for (UUID supplierId : supplierIds) {
            // Count products for this supplier by fetching page 0 with size 1 and checking totalElements
            Page<Product> page = marketplaceRepositoryPort.findPublishedProducts(PageRequest.of(0, 1));
            counts.put(supplierId, countPublishedProductsForSupplier(supplierId));
        }
        return counts;
    }

    private int countPublishedProductsForSupplier(UUID supplierId) {
        // Count products from this supplier by fetching all and filtering
        Page<Product> allProducts = marketplaceRepositoryPort.findPublishedProducts(PageRequest.of(0, Integer.MAX_VALUE));
        return (int) allProducts.getContent()
                .stream()
                .filter(p -> p.organizationId().equals(supplierId))
                .count();
    }
}
