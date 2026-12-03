package com.b2bvista.backend.commerce.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateCartItemRequest(
        @NotNull @Min(1) @Max(10_000) Integer quantity
) {
}
