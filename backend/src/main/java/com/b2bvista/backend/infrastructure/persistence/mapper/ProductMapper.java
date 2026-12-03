package com.b2bvista.backend.infrastructure.persistence.mapper;

import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public Product toDomain(ProductEntity entity) {
        if (entity == null) {
            return null;
        }

        return new Product(
                entity.getId(),
                entity.getOrganization().getId(),
                entity.getName(),
                entity.getSlug(),
                entity.getSku(),
                entity.getBasePrice(),
                entity.getCurrency(),
                entity.getUnit(),
                entity.getPublicationStatus(),
                entity.isActive(),
                entity.isDeleted(),
                entity.getImageUrl(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public ProductEntity toEntity(Product domain, OrganizationJpaEntity organization) {
        if (domain == null) {
            return null;
        }

        ProductEntity entity = new ProductEntity();
        entity.setId(domain.id());
        entity.setOrganization(organization);
        entity.setName(domain.name());
        entity.setSlug(domain.slug());
        entity.setSku(domain.sku());
        entity.setBasePrice(domain.basePrice());
        entity.setCurrency(domain.currency());
        entity.setUnit(domain.unit());
        entity.setPublicationStatus(domain.publicationStatus());
        entity.setActive(domain.active());
        entity.setDeleted(domain.deleted());
        entity.setImageUrl(domain.imageUrl());
        entity.setCreatedAt(domain.createdAt());
        entity.setUpdatedAt(domain.updatedAt());
        return entity;
    }
}
