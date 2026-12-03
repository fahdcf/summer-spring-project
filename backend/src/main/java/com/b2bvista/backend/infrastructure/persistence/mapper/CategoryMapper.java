package com.b2bvista.backend.infrastructure.persistence.mapper;

import org.springframework.stereotype.Component;

import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.infrastructure.persistence.entity.CategoryEntity;

@Component
public class CategoryMapper {

    public Category toDomain(CategoryEntity entity) {
        if (entity == null) {
            return null;
        }
        return new Category(
                entity.getId(),
                entity.getParent() != null ? entity.getParent().getId() : null,
                entity.getOrganizationId(),
                entity.getNameFr(),
                entity.getNameAr(),
                entity.getNameEn(),
                entity.getSlug(),
                entity.getDescriptionFr(),
                entity.getDescriptionAr(),
                entity.getDescriptionEn(),
                entity.getSortOrder(),
                entity.isActive(),
                entity.isDeleted(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public CategoryEntity toEntity(Category domain, CategoryEntity parentEntity) {
        if (domain == null) {
            return null;
        }
        CategoryEntity entity = new CategoryEntity();
        entity.setId(domain.id());
        entity.setParent(parentEntity);
        entity.setOrganizationId(domain.organizationId());
        entity.setNameFr(domain.nameFr());
        entity.setNameAr(domain.nameAr());
        entity.setNameEn(domain.nameEn());
        entity.setSlug(domain.slug());
        entity.setDescriptionFr(domain.descriptionFr());
        entity.setDescriptionAr(domain.descriptionAr());
        entity.setDescriptionEn(domain.descriptionEn());
        entity.setSortOrder(domain.sortOrder());
        entity.setActive(domain.active());
        entity.setDeleted(domain.deleted());
        entity.setCreatedAt(domain.createdAt());
        entity.setUpdatedAt(domain.updatedAt());
        return entity;
    }
}