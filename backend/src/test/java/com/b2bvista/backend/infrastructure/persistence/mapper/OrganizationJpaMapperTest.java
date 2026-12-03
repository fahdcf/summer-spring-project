package com.b2bvista.backend.infrastructure.persistence.mapper;

import com.b2bvista.backend.domain.model.Organization;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OrganizationJpaMapperTest {

    private final OrganizationJpaMapper mapper = new OrganizationJpaMapper();

    @Test
    void toDomainMapsAllFields() {
        UUID id = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-07-10T10:00:00Z");
        OffsetDateTime updatedAt = OffsetDateTime.parse("2026-07-10T11:00:00Z");

        OrganizationJpaEntity entity = new OrganizationJpaEntity();
        entity.setId(id);
        entity.setType(OrganizationType.SUPPLIER);
        entity.setName("Supplier One");
        entity.setSlug("supplier-one");
        entity.setLogoUrl("https://example.com/logo.png");
        entity.setBannerUrl("https://example.com/banner.png");
        entity.setProfessionalEmail("contact@supplier.test");
        entity.setIce("001234567890");
        entity.setAddress("1 Market Street");
        entity.setPhone("+212600000000");
        entity.setStatus(OrganizationStatus.ACTIVE);
        entity.setDeleted(false);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);

        Organization domain = mapper.toDomain(entity);

        assertThat(domain.id()).isEqualTo(id);
        assertThat(domain.type()).isEqualTo(OrganizationType.SUPPLIER);
        assertThat(domain.name()).isEqualTo("Supplier One");
        assertThat(domain.slug()).isEqualTo("supplier-one");
        assertThat(domain.logoUrl()).isEqualTo("https://example.com/logo.png");
        assertThat(domain.bannerUrl()).isEqualTo("https://example.com/banner.png");
        assertThat(domain.professionalEmail()).isEqualTo("contact@supplier.test");
        assertThat(domain.ice()).isEqualTo("001234567890");
        assertThat(domain.address()).isEqualTo("1 Market Street");
        assertThat(domain.phone()).isEqualTo("+212600000000");
        assertThat(domain.status()).isEqualTo(OrganizationStatus.ACTIVE);
        assertThat(domain.deleted()).isFalse();
        assertThat(domain.createdAt()).isEqualTo(createdAt);
        assertThat(domain.updatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void toEntityMapsAllFields() {
        UUID id = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-07-10T10:00:00Z");
        OffsetDateTime updatedAt = OffsetDateTime.parse("2026-07-10T11:00:00Z");

        Organization domain = new Organization(
                id,
                OrganizationType.ESTABLISHMENT,
                "Cafe Atlas",
                "cafe-atlas",
                null,
                "https://example.com/banner.png",
                "contact@atlas.test",
                "009876543210",
                "2 Avenue Hassan II",
                "+212611111111",
                OrganizationStatus.SUSPENDED,
                true,
                createdAt,
                updatedAt
        );

        OrganizationJpaEntity entity = mapper.toEntity(domain);

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getType()).isEqualTo(OrganizationType.ESTABLISHMENT);
        assertThat(entity.getName()).isEqualTo("Cafe Atlas");
        assertThat(entity.getSlug()).isEqualTo("cafe-atlas");
        assertThat(entity.getLogoUrl()).isNull();
        assertThat(entity.getBannerUrl()).isEqualTo("https://example.com/banner.png");
        assertThat(entity.getProfessionalEmail()).isEqualTo("contact@atlas.test");
        assertThat(entity.getIce()).isEqualTo("009876543210");
        assertThat(entity.getAddress()).isEqualTo("2 Avenue Hassan II");
        assertThat(entity.getPhone()).isEqualTo("+212611111111");
        assertThat(entity.getStatus()).isEqualTo(OrganizationStatus.SUSPENDED);
        assertThat(entity.isDeleted()).isTrue();
        assertThat(entity.getCreatedAt()).isEqualTo(createdAt);
        assertThat(entity.getUpdatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void returnsNullWhenInputIsNull() {
        assertThat(mapper.toDomain(null)).isNull();
        assertThat(mapper.toEntity(null)).isNull();
    }
}
