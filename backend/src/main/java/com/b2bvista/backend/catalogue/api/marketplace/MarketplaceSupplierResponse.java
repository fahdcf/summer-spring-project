package com.b2bvista.backend.catalogue.api.marketplace;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Marketplace popular supplier item.
 */
public record MarketplaceSupplierResponse(
        UUID id,
        String name,
        int productCount
) {
}
