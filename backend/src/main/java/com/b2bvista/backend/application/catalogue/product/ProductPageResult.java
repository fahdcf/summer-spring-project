package com.b2bvista.backend.application.catalogue.product;

import java.util.List;

public record ProductPageResult(
        List<ProductDetails> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious
) {
}
