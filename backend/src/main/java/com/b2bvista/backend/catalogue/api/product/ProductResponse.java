package com.b2bvista.backend.catalogue.api.product;

import com.b2bvista.backend.catalogue.api.CategoryResponse;
import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ProductResponse(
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
        ProductTranslationsResponse translations,
        List<UUID> categoryIds,
        List<CategoryResponse> categories,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
