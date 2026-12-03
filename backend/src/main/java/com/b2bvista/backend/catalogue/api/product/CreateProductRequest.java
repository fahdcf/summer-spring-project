package com.b2bvista.backend.catalogue.api.product;

import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateProductRequest(
        @NotNull @Valid ProductTranslationsRequest translations,

        @Size(max = 100, message = "SKU must be at most 100 characters")
        String sku,

        @NotNull
        @PositiveOrZero(message = "Base price must be greater than or equal to zero")
        BigDecimal basePrice,

        @NotBlank(message = "Currency is required")
        @Size(min = 3, max = 3, message = "Currency must be a 3-letter code")
        String currency,

        @NotNull(message = "Product unit is required")
        ProductUnit unit,

        @NotNull(message = "Publication status is required")
        PublicationStatus publicationStatus,

        boolean active,

        @NotEmpty(message = "At least one category is required")
        List<@NotNull(message = "Category identifier cannot be null") UUID> categoryIds
) {}
