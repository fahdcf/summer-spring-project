package com.b2bvista.backend.infrastructure.persistence.adapter;

import com.b2bvista.backend.application.port.out.CategoryRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.infrastructure.persistence.entity.CategoryEntity;
import com.b2bvista.backend.infrastructure.persistence.mapper.CategoryMapper;
import com.b2bvista.backend.infrastructure.persistence.repository.CategoryRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductCategoryRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@Transactional
public class CategoryPersistenceAdapter implements CategoryRepositoryPort {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final ProductCategoryRepository productCategoryRepository;

    public CategoryPersistenceAdapter(
            CategoryRepository categoryRepository,
            CategoryMapper categoryMapper,
            ProductCategoryRepository productCategoryRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.categoryMapper = categoryMapper;
        this.productCategoryRepository = productCategoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Category> findById(UUID id) {
        return categoryRepository.findById(id).map(categoryMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Category> findBySlug(String slug) {
        return categoryRepository.findBySlug(slug).map(categoryMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Category> findAll() {
        return categoryRepository.findAllByOrderBySortOrderAsc()
                .stream()
                .map(categoryMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Category> findRootCategories() {
        return categoryRepository.findByParentIsNullOrderBySortOrderAsc()
                .stream()
                .map(categoryMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Category> findChildren(UUID parentId) {
        return categoryRepository.findByParentIdOrderBySortOrderAsc(parentId)
                .stream()
                .map(categoryMapper::toDomain)
                .toList();
    }

    @Override
    public Category save(Category category) {
        CategoryEntity parent = null;
        if (category.parentId() != null) {
            parent = categoryRepository.findById(category.parentId()).orElse(null);
        }
        CategoryEntity entity = categoryMapper.toEntity(category, parent);
        CategoryEntity saved = categoryRepository.save(entity);
        return categoryMapper.toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBySlug(String slug) {
        return categoryRepository.findBySlug(slug).isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBySlugGlobally(String slug) {
        return categoryRepository.existsBySlugGlobally(slug);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBySlugGloballyAndIdNot(String slug, UUID excludedId) {
        return categoryRepository.existsBySlugGloballyAndIdNot(slug, excludedId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByParentIdAndDeletedFalse(UUID parentId) {
        return categoryRepository.existsByParentIdAndDeletedFalse(parentId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsActiveProductByCategoryId(UUID categoryId) {
        return productCategoryRepository.existsActiveProductByCategoryId(categoryId);
    }
}
