package com.b2bvista.backend.application.catalogue;

import java.util.UUID;

public record CreateCategoryCommand(
        String nameFr,
        String nameAr,
        String nameEn,
        String descriptionFr,
        String descriptionAr,
        String descriptionEn,
        UUID parentId,
        UUID organizationId,
        int sortOrder
) {}