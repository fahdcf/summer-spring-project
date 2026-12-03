package com.b2bvista.backend.commerce.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CartItemRequest(
        @NotNull UUID productId,
        @Min(1) @Max(10_000) Integer quantity
) {
    public int normalizedQuantity() {
        return quantity == null ? 1 : quantity;
    }
}
