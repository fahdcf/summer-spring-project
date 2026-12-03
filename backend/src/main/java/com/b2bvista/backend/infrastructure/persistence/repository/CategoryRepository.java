package com.b2bvista.backend.infrastructure.persistence.repository;

import com.b2bvista.backend.infrastructure.persistence.entity.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<CategoryEntity, UUID> {

    Optional<CategoryEntity> findBySlug(String slug);

    List<CategoryEntity> findByParentIdOrderBySortOrderAsc(UUID parentId);

    List<CategoryEntity> findByParentIsNullOrderBySortOrderAsc();

    List<CategoryEntity> findAllByOrderBySortOrderAsc();

    boolean existsByParentIdAndDeletedFalse(UUID parentId);

    @Query(value = "SELECT EXISTS(SELECT 1 FROM categories WHERE slug = :slug)", nativeQuery = true)
    boolean existsBySlugGlobally(@Param("slug") String slug);

    @Query(value = "SELECT EXISTS(SELECT 1 FROM categories WHERE slug = :slug AND id != :id)", nativeQuery = true)
    boolean existsBySlugGloballyAndIdNot(@Param("slug") String slug, @Param("id") UUID id);
}
