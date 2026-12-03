package com.b2bvista.backend.fixtures;

import java.math.BigDecimal;
import java.util.UUID;

public class ProductFactory {

    public record TestProduct(
            UUID id,
            UUID organizationId,
            String name,
            String slug,
            String sku,
            BigDecimal basePrice,
            String unit,
            String publicationStatus
    ) {}

    public static TestProduct createWidget(UUID organizationId) {
        return new TestProduct(
                UUID.fromString("20000000-0000-0000-0000-000000000001"),
                organizationId,
                "Industrial Grade Widget",
                "industrial-grade-widget",
                "PROD-SKU-001",
                new BigDecimal("149.99"),
                "PIECE",
                "PUBLISHED"
        );
    }
}