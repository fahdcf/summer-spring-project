package com.b2bvista.backend.establishment.api;

import java.util.UUID;

public record OrganizationResponse(
        UUID organizationId,
        String name,
        String phone,
        String address
) {
}
