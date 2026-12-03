package com.b2bvista.backend.domain.model;

import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.domain.model.enums.ProductUnit;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record Product(
        UUID id,
        UUID organizationId,
        String name,
        String slug,
        String sku,
        BigDecimal basePrice,
        String currency,
        ProductUnit unit,
        PublicationStatus publicationStatus,
        boolean active,
        boolean deleted,
        String imageUrl,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public Product(
            UUID id, UUID organizationId, String name, String slug, String sku,
            BigDecimal basePrice, String currency, ProductUnit unit,
            PublicationStatus publicationStatus, boolean active, boolean deleted,
            OffsetDateTime createdAt, OffsetDateTime updatedAt
    ) {
        this(id, organizationId, name, slug, sku, basePrice, currency, unit,
                publicationStatus, active, deleted, null, createdAt, updatedAt);
    }
}
