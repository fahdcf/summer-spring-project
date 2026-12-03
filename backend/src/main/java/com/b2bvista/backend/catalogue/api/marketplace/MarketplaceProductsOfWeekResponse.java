package com.b2bvista.backend.catalogue.api.marketplace;

import java.util.List;

/**
 * Marketplace products of the week response (max 8).
 * Products published or updated within the last 7 days, sorted by updated_at DESC.
 */
public record MarketplaceProductsOfWeekResponse(
        List<MarketplaceProductResponse> items
) {
}
