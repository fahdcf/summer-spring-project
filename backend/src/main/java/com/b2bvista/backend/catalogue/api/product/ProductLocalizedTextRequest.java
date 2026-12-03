package com.b2bvista.backend.catalogue.api.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductLocalizedTextRequest(
        @NotBlank(message = "Product title is required")
        @Size(max = 255, message = "Product title must be at most 255 characters")
        String title,

        @Size(max = 4000, message = "Product description must be at most 4000 characters")
        String description
) {}
