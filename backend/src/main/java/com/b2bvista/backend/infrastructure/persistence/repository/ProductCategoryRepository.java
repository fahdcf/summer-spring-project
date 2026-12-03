package com.b2bvista.backend.infrastructure.persistence.repository;

import com.b2bvista.backend.infrastructure.persistence.entity.ProductCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductCategoryRepository extends JpaRepository<ProductCategoryEntity, UUID> {

    Optional<ProductCategoryEntity> findByProductIdAndCategoryId(UUID productId, UUID categoryId);

    List<ProductCategoryEntity> findByProductId(UUID productId);

    void deleteByProductIdAndCategoryId(UUID productId, UUID categoryId);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM product_categories pc
                JOIN products p ON p.id = pc.product_id
                WHERE pc.category_id = :categoryId
                  AND p.is_active = true
                  AND p.is_deleted = false
            )""", nativeQuery = true)
    boolean existsActiveProductByCategoryId(@Param("categoryId") UUID categoryId);
}
