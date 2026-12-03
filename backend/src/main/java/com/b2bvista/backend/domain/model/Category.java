package com.b2bvista.backend.domain.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public record Category(
        UUID id,
        UUID parentId,
        UUID organizationId,
        String nameFr,
        String nameAr,
        String nameEn,
        String slug,
        String descriptionFr,
        String descriptionAr,
        String descriptionEn,
        int sortOrder,
        boolean active,
        boolean deleted,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}