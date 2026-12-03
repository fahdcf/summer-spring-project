package com.b2bvista.backend.infrastructure.security;

import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.UserRole;
import java.util.UUID;

public record TenantData(
    UUID organizationId,
    OrganizationType organizationType,
    UserRole role,
    PreferredLocale preferredLocale,
    UUID userId
) {
    public TenantData(
        UUID organizationId,
        OrganizationType organizationType,
        UserRole role,
        PreferredLocale preferredLocale
    ) {
        this(organizationId, organizationType, role, preferredLocale, null);
    }

    public PreferredLocale preferredLocaleOrDefault() {
        return preferredLocale == null ? PreferredLocale.FR : preferredLocale;
    }
}
