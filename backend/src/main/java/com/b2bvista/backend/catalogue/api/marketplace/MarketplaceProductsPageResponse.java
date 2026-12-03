package com.b2bvista.backend.catalogue.api.marketplace;

import java.util.List;

/**
 * Marketplace products paginated response (16 per page).
 */
public record MarketplaceProductsPageResponse(
        List<MarketplaceProductResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious
) {
}
