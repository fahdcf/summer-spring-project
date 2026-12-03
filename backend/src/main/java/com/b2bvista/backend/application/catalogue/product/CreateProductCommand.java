package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateProductCommand(
        ProductTranslationsCommand translations,
        String sku,
        BigDecimal basePrice,
        String currency,
        ProductUnit unit,
        PublicationStatus publicationStatus,
        boolean active,
        List<UUID> categoryIds
) {
    public CreateProductCommand(
            ProductTranslationsCommand translations,
            String sku,
            BigDecimal basePrice,
            String currency,
            ProductUnit unit,
            List<UUID> categoryIds
    ) {
        this(translations, sku, basePrice, currency, unit, PublicationStatus.DRAFT, true, categoryIds);
    }
}
