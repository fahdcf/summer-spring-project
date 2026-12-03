package com.b2bvista.backend.infrastructure.persistence.repository;

import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<ProductEntity, UUID> {

    Optional<ProductEntity> findBySlug(String slug);

    List<ProductEntity> findByOrganizationId(UUID organizationId);

    Optional<ProductEntity> findByIdAndOrganizationId(UUID id, UUID organizationId);

    boolean existsBySlugAndOrganizationId(String slug, UUID organizationId);

    @Modifying
    @Query(value = """
            UPDATE products
            SET is_deleted = TRUE, is_active = FALSE, updated_at = NOW()
            WHERE id = :productId
              AND organization_id = :organizationId
              AND is_deleted = FALSE
            """, nativeQuery = true)
    int softDeleteByIdAndOrganizationId(
            @Param("productId") UUID productId,
            @Param("organizationId") UUID organizationId
    );

    @Modifying
    @Query(value = """
            UPDATE products
            SET is_deleted = FALSE, is_active = TRUE, updated_at = NOW()
            WHERE id = :productId
              AND organization_id = :organizationId
              AND is_active = FALSE
            """, nativeQuery = true)
    int activateByIdAndOrganizationId(
            @Param("productId") UUID productId,
            @Param("organizationId") UUID organizationId
    );

    @Modifying
    @Query(value = """
            UPDATE products
            SET is_active = FALSE, updated_at = NOW()
            WHERE id = :productId
              AND organization_id = :organizationId
              AND is_deleted = FALSE
              AND is_active = TRUE
            """, nativeQuery = true)
    int deactivateByIdAndOrganizationId(
            @Param("productId") UUID productId,
            @Param("organizationId") UUID organizationId
    );

    // =========================================================================
    // Marketplace queries — no tenant filtering
    // =========================================================================

    @Query(value = """
            SELECT p FROM ProductEntity p
            WHERE p.deleted = false
              AND p.publicationStatus = 'PUBLISHED'
              AND p.active = true
              AND p.organization.type = 'SUPPLIER'
              AND p.organization.status = 'ACTIVE'
              AND p.organization.deleted = false
            ORDER BY p.updatedAt DESC, p.id
            """)
    Page<ProductEntity> findPublishedProducts(Pageable pageable);

    @Query(value = """
            SELECT p FROM ProductEntity p
            WHERE p.deleted = false
              AND p.publicationStatus = 'PUBLISHED'
              AND p.active = true
              AND p.organization.type = 'SUPPLIER'
              AND p.organization.status = 'ACTIVE'
              AND p.organization.deleted = false
              AND p.organization.id = :organizationId
            ORDER BY p.updatedAt DESC, p.id
            """)
    Page<ProductEntity> findPublishedProductsByOrganizationId(
            @Param("organizationId") UUID organizationId,
            Pageable pageable
    );

    @Query(value = """
            SELECT p FROM ProductEntity p
            WHERE p.deleted = false
              AND p.publicationStatus = 'PUBLISHED'
              AND p.active = true
              AND p.organization.type = 'SUPPLIER'
              AND p.organization.status = 'ACTIVE'
              AND p.organization.deleted = false
              AND p.updatedAt >= :sevenDaysAgo
            ORDER BY p.updatedAt DESC, p.id
            """)
    List<ProductEntity> findProductsOfWeek(@Param("sevenDaysAgo") OffsetDateTime sevenDaysAgo);

    @Query(value = """
            SELECT p.organization_id AS org_id, COUNT(p.id) AS product_count
            FROM products p
            JOIN organizations supplier ON supplier.id = p.organization_id
            WHERE supplier.type = 'SUPPLIER' AND supplier.status = 'ACTIVE' AND supplier.is_deleted = false
              AND p.is_deleted = false
              AND p.publication_status = 'PUBLISHED'
              AND p.is_active = true
            GROUP BY p.organization_id
            ORDER BY product_count DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<Object[]> findPopularSupplierIdsWithCounts(@Param("limit") int limit);

    @Query(value = """
            SELECT p FROM ProductEntity p
            WHERE p.id = :productId
              AND p.deleted = false
              AND p.publicationStatus = 'PUBLISHED'
              AND p.active = true
              AND p.organization.type = 'SUPPLIER'
              AND p.organization.status = 'ACTIVE'
              AND p.organization.deleted = false
            """)
    Optional<ProductEntity> findPublishedProductById(@Param("productId") UUID productId);
}
