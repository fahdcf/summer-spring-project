package com.b2bvista.backend.catalogue.api;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Category representation")
public record CategoryResponse(
        @Schema(description = "Unique Category identifier", example = "9a693f57-cdbb-47de-b74f-fca25e73cb54")
        UUID id,

        @Schema(description = "French Category name", example = "Fruits et légumes")
        String nameFr,

        @Schema(description = "Arabic Category name", example = "الفواكه والخضروات")
        String nameAr,

        @Schema(description = "English Category name", example = "Fresh Produce")
        String nameEn,

        @Schema(description = "URL-friendly unique identifier generated from the English name", example = "fresh-produce")
        String slug,

        @Schema(description = "French description", example = "Fruits et légumes frais")
        String descriptionFr,

        @Schema(description = "Arabic description", example = "فواكه وخضروات طازجة")
        String descriptionAr,

        @Schema(description = "English description", example = "Fresh fruits and vegetables")
        String descriptionEn,

        @Schema(description = "Parent Category identifier. Null means root Category", nullable = true)
        UUID parentId,

        @Schema(description = "Organization identifier. Null for global system categories", nullable = true)
        UUID organizationId,

        @Schema(description = "Whether the Category is active", example = "true")
        boolean active,

        @Schema(description = "Display ordering position", example = "1")
        int sortOrder,

        @Schema(description = "Creation timestamp", example = "2026-07-21T10:00:00Z")
        OffsetDateTime createdAt,

        @Schema(description = "Last update timestamp", example = "2026-07-21T10:00:00Z")
        OffsetDateTime updatedAt
) {}