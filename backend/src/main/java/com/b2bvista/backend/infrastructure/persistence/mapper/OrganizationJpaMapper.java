package com.b2bvista.backend.infrastructure.persistence.mapper;

import com.b2bvista.backend.domain.model.Organization;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class OrganizationJpaMapper {

    public Organization toDomain(OrganizationJpaEntity entity) {
        if (entity == null) {
            return null;
        }

        return new Organization(
                entity.getId(),
                entity.getType(),
                entity.getName(),
                entity.getSlug(),
                entity.getLogoUrl(),
                entity.getBannerUrl(),
                entity.getProfessionalEmail(),
                entity.getIce(),
                entity.getAddress(),
                entity.getPhone(),
                entity.getStatus(),
                entity.isDeleted(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public OrganizationJpaEntity toEntity(Organization domain) {
        if (domain == null) {
            return null;
        }

        OrganizationJpaEntity entity = new OrganizationJpaEntity();
        entity.setId(domain.id());
        entity.setType(domain.type());
        entity.setName(domain.name());
        entity.setSlug(domain.slug());
        entity.setLogoUrl(domain.logoUrl());
        entity.setBannerUrl(domain.bannerUrl());
        entity.setProfessionalEmail(domain.professionalEmail());
        entity.setIce(domain.ice());
        entity.setAddress(domain.address());
        entity.setPhone(domain.phone());
        entity.setStatus(domain.status());
        entity.setDeleted(domain.deleted());
        entity.setCreatedAt(domain.createdAt());
        entity.setUpdatedAt(domain.updatedAt());
        return entity;
    }
}
