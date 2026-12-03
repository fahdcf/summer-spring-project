package com.b2bvista.backend.catalogue.api.marketplace;

import java.util.List;

/**
 * Marketplace popular suppliers response (max 6).
 * Suppliers with the most published products.
 */
public record MarketplacePopularSuppliersResponse(
        List<MarketplaceSupplierResponse> items
) {
}
