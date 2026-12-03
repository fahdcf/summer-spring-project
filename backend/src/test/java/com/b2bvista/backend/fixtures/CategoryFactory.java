package com.b2bvista.backend.fixtures;

import java.util.UUID;

public class CategoryFactory {

    public record TestCategory(
            UUID id,
            String nameFr,
            String nameAr,
            String nameEn,
            String slug
    ) {}

    public static TestCategory createBeverages() {
        return new TestCategory(
                UUID.fromString("10000000-0000-0000-0000-000000000001"),
                "Boissons Test",
                "مشروبات اختبار",
                "Test Beverages",
                "test-beverages"
        );
    }
}