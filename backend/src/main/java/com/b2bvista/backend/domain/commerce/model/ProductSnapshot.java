package com.b2bvista.backend.domain.commerce.model;

import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.domain.model.enums.ProductUnit;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable, value-type copy of a {@code Product} captured at the moment of sale.
 * <p>
 * This is a pure domain record (no JPA/framework dependency). It intentionally
 * references only primitive/value fields flattened from the live {@code Product},
 * never the live entity, so that the snapshot remains stable for auditability
 * (ADR-005 traceability, INSERT-only persistence).
 */
public record ProductSnapshot(
        UUID id,
        UUID sourceProductId,
        UUID organizationId,
        String name,
        String slug,
        String sku,
        BigDecimal basePrice,
        String currency,
        ProductUnit unit,
        PublicationStatus publicationStatus,
        String imageUrl,
        OffsetDateTime capturedAt
) {
}