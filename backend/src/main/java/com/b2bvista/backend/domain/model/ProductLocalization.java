package com.b2bvista.backend.domain.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ProductLocalization(
        UUID id,
        UUID productId,
        String language,
        String name,
        String description,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
