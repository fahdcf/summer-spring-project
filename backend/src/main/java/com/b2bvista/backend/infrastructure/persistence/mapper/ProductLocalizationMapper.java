package com.b2bvista.backend.infrastructure.persistence.mapper;

import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductLocalizationEntity;
import org.springframework.stereotype.Component;

@Component
public class ProductLocalizationMapper {

    public ProductLocalization toDomain(ProductLocalizationEntity entity) {
        if (entity == null) {
            return null;
        }

        return new ProductLocalization(
                entity.getId(),
                entity.getProduct().getId(),
                entity.getLanguage(),
                entity.getName(),
                entity.getDescription(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public ProductLocalizationEntity toEntity(ProductLocalization domain, ProductEntity product) {
        if (domain == null) {
            return null;
        }

        ProductLocalizationEntity entity = new ProductLocalizationEntity();
        entity.setId(domain.id());
        entity.setProduct(product);
        entity.setLanguage(domain.language());
        entity.setName(domain.name());
        entity.setDescription(domain.description());
        entity.setCreatedAt(domain.createdAt());
        entity.setUpdatedAt(domain.updatedAt());
        return entity;
    }
}
