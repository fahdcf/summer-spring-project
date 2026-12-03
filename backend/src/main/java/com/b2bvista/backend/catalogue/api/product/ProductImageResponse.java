package com.b2bvista.backend.catalogue.api.product;

import java.util.UUID;

public record ProductImageResponse(UUID productId, String imageUrl) {
}
