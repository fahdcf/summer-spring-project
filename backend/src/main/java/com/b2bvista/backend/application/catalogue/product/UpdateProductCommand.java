package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record UpdateProductCommand(
        UUID productId,
        ProductTranslationsCommand translations,
        String sku,
        BigDecimal basePrice,
        String currency,
        ProductUnit unit,
        PublicationStatus publicationStatus,
        boolean active,
        List<UUID> categoryIds
) {}
