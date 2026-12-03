package com.b2bvista.backend.application.catalogue;

import java.util.UUID;

public record UpdateCategoryCommand(
        UUID id,
        String nameFr,
        String nameAr,
        String nameEn,
        String slug,
        String descriptionFr,
        String descriptionAr,
        String descriptionEn,
        UUID parentId,
        int sortOrder,
        boolean active
) {
    public UUID categoryId() {
        return id;
    }
}
