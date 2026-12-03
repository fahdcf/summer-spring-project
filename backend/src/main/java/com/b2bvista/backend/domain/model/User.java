package com.b2bvista.backend.domain.model;

import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record User(
        UUID id,
        String clerkUserId,
        UUID organizationId,
        UserRole role,
        String preferredLocale,
        UserStatus status,
        boolean deleted,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
