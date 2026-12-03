package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;

import java.util.List;
import java.util.UUID;

public record ProductDetails(
        Product product,
        List<ProductLocalization> localizations,
        List<UUID> categoryIds,
        List<Category> categories
) {}
