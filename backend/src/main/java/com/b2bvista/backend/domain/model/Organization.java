package com.b2bvista.backend.domain.model;

import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;

import java.time.OffsetDateTime;
import java.util.UUID;

public record Organization(
        UUID id,
        OrganizationType type,
        String name,
        String slug,
        String logoUrl,
        String bannerUrl,
        String professionalEmail,
        String ice,
        String address,
        String phone,
        OrganizationStatus status,
        boolean deleted,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
