package com.b2bvista.backend.infrastructure.persistence.mapper;

import com.b2bvista.backend.domain.model.User;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UserJpaMapperTest {

    private final UserJpaMapper mapper = new UserJpaMapper();

    @Test
    void toDomainMapsAllFields() {
        UUID id = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-07-10T10:00:00Z");
        OffsetDateTime updatedAt = OffsetDateTime.parse("2026-07-10T11:00:00Z");

        UserJpaEntity entity = new UserJpaEntity();
        entity.setId(id);
        entity.setClerkUserId("user_123");
        entity.setOrganization(organizationEntity(organizationId));
        entity.setRole(UserRole.OWNER);
        entity.setPreferredLocale("fr");
        entity.setStatus(UserStatus.ACTIVE);
        entity.setDeleted(false);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);

        User domain = mapper.toDomain(entity);

        assertThat(domain.id()).isEqualTo(id);
        assertThat(domain.clerkUserId()).isEqualTo("user_123");
        assertThat(domain.organizationId()).isEqualTo(organizationId);
        assertThat(domain.role()).isEqualTo(UserRole.OWNER);
        assertThat(domain.preferredLocale()).isEqualTo("fr");
        assertThat(domain.status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(domain.deleted()).isFalse();
        assertThat(domain.createdAt()).isEqualTo(createdAt);
        assertThat(domain.updatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void toEntityMapsAllFields() {
        UUID id = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-07-10T10:00:00Z");
        OffsetDateTime updatedAt = OffsetDateTime.parse("2026-07-10T11:00:00Z");
        OrganizationJpaEntity organization = organizationEntity(organizationId);

        User domain = new User(
                id,
                "user_456",
                organizationId,
                UserRole.SUPERADMIN,
                "en",
                UserStatus.SUSPENDED,
                true,
                createdAt,
                updatedAt
        );

        UserJpaEntity entity = mapper.toEntity(domain, organization);

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getClerkUserId()).isEqualTo("user_456");
        assertThat(entity.getOrganization()).isSameAs(organization);
        assertThat(entity.getRole()).isEqualTo(UserRole.SUPERADMIN);
        assertThat(entity.getPreferredLocale()).isEqualTo("en");
        assertThat(entity.getStatus()).isEqualTo(UserStatus.SUSPENDED);
        assertThat(entity.isDeleted()).isTrue();
        assertThat(entity.getCreatedAt()).isEqualTo(createdAt);
        assertThat(entity.getUpdatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void returnsNullWhenInputIsNull() {
        assertThat(mapper.toDomain(null)).isNull();
        assertThat(mapper.toEntity(null, organizationEntity(UUID.randomUUID()))).isNull();
    }

    private OrganizationJpaEntity organizationEntity(UUID id) {
        OrganizationJpaEntity organization = new OrganizationJpaEntity();
        organization.setId(id);
        organization.setType(OrganizationType.SUPPLIER);
        organization.setName("B2B Vista Platform");
        organization.setSlug("b2b-vista-platform");
        organization.setStatus(OrganizationStatus.ACTIVE);
        organization.setDeleted(false);
        organization.setCreatedAt(OffsetDateTime.parse("2026-07-10T09:00:00Z"));
        organization.setUpdatedAt(OffsetDateTime.parse("2026-07-10T09:00:00Z"));
        return organization;
    }
}
