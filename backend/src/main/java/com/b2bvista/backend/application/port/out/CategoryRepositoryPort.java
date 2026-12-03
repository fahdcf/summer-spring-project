package com.b2bvista.backend.application.port.out;

import com.b2bvista.backend.domain.model.Category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepositoryPort {

    Optional<Category> findById(UUID id);

    Optional<Category> findBySlug(String slug);

    List<Category> findAll();

    List<Category> findRootCategories();

    List<Category> findChildren(UUID parentId);

    Category save(Category category);

    boolean existsBySlug(String slug);

    boolean existsBySlugGlobally(String slug);

    boolean existsBySlugGloballyAndIdNot(String slug, UUID excludedId);

    boolean existsByParentIdAndDeletedFalse(UUID parentId);

    boolean existsActiveProductByCategoryId(UUID categoryId);
}
