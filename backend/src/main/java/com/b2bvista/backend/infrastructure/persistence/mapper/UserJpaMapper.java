package com.b2bvista.backend.infrastructure.persistence.mapper;

import com.b2bvista.backend.domain.model.User;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class UserJpaMapper {

    public User toDomain(UserJpaEntity entity) {
        if (entity == null) {
            return null;
        }

        return new User(
                entity.getId(),
                entity.getClerkUserId(),
                entity.getOrganization().getId(),
                entity.getRole(),
                entity.getPreferredLocale(),
                entity.getStatus(),
                entity.isDeleted(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public UserJpaEntity toEntity(User domain, OrganizationJpaEntity organization) {
        if (domain == null) {
            return null;
        }

        UserJpaEntity entity = new UserJpaEntity();
        entity.setId(domain.id());
        entity.setClerkUserId(domain.clerkUserId());
        entity.setOrganization(organization);
        entity.setRole(domain.role());
        entity.setPreferredLocale(domain.preferredLocale());
        entity.setStatus(domain.status());
        entity.setDeleted(domain.deleted());
        entity.setCreatedAt(domain.createdAt());
        entity.setUpdatedAt(domain.updatedAt());
        return entity;
    }
}
