package com.b2bvista.backend.domain.commerce.model;

import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable, value-type copy of a {@code User} identity captured at the moment
 * of an order event.
 * <p>
 * Pure domain record (no JPA/framework dependency). Holds only flattened
 * value fields from the live {@code User}, never the live entity, preserving
 * auditability of who acted (ADR-005 traceability, INSERT-only persistence).
 */
public record UserSnapshot(
        UUID id,
        UUID sourceUserId,
        UUID organizationId,
        String clerkUserId,
        UserRole role,
        String preferredLocale,
        UserStatus status,
        OffsetDateTime capturedAt
) {
}