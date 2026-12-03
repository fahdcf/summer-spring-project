package com.b2bvista.backend.infrastructure.persistence.repository;

import com.b2bvista.backend.infrastructure.persistence.entity.ProductLocalizationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductLocalizationRepository extends JpaRepository<ProductLocalizationEntity, UUID> {

    List<ProductLocalizationEntity> findByProductId(UUID productId);

    Optional<ProductLocalizationEntity> findByProductIdAndLanguage(UUID productId, String language);
}
