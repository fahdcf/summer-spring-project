package com.b2bvista.backend.catalogue.api.marketplace;

import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Marketplace product response DTO.
 * Includes title (with locale + FR fallback), price, unit, image, supplier name, and categories.
 */
public record MarketplaceProductResponse(
        UUID id,
        UUID organizationId,
        String organizationName,
        String title,
        String description,
        BigDecimal basePrice,
        String currency,
        ProductUnit unit,
        String imageUrl,
        List<UUID> categoryIds,
        OffsetDateTime updatedAt,
        OffsetDateTime createdAt
) {
}
