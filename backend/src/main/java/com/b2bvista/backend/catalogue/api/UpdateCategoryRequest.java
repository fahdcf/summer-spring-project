package com.b2bvista.backend.catalogue.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.UUID;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request body for updating an existing Category")
public record UpdateCategoryRequest(
        @Schema(description = "French Category name", example = "Fruits et légumes")
        @NotBlank(message = "French name is required")
        @Size(max = 150, message = "French name must be at most 150 characters")
        String nameFr,

        @Schema(description = "Arabic Category name", example = "الفواكه والخضروات")
        @NotBlank(message = "Arabic name is required")
        @Size(max = 150, message = "Arabic name must be at most 150 characters")
        String nameAr,

        @Schema(description = "English Category name", example = "Fresh Produce")
        @NotBlank(message = "English name is required")
        @Size(max = 150, message = "English name must be at most 150 characters")
        String nameEn,

        @Schema(description = "URL-friendly slug", example = "fruits-et-legumes", nullable = true)
        @Size(max = 150, message = "Slug must be at most 150 characters")
        @Pattern(regexp = "^[a-z0-9-]*$", message = "Slug must contain only lowercase letters, numbers, and hyphens")
        String slug,

        @Schema(description = "French description", example = "Fruits et légumes frais")
        @Size(max = 500, message = "French description must be at most 500 characters")
        String descriptionFr,

        @Schema(description = "Arabic description", example = "فواكه وخضروات طازجة")
        @Size(max = 500, message = "Arabic description must be at most 500 characters")
        String descriptionAr,

        @Schema(description = "English description", example = "Fresh fruits and vegetables")
        @Size(max = 500, message = "English description must be at most 500 characters")
        String descriptionEn,

        @Schema(description = "Optional parent Category identifier. Null means root Category", nullable = true)
        UUID parentId,

        @Schema(description = "Display ordering position", example = "1", minimum = "0")
        @PositiveOrZero(message = "Sort order must not be negative")
        int sortOrder,

        @Schema(description = "Whether the Category is active", example = "true")
        boolean active
) {}
