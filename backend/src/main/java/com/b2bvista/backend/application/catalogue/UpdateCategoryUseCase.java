package com.b2bvista.backend.application.catalogue;

import com.b2bvista.backend.application.port.out.CategoryRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class UpdateCategoryUseCase {

    private final CategoryRepositoryPort categoryRepository;

    public UpdateCategoryUseCase(CategoryRepositoryPort categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public Category execute(UpdateCategoryCommand command) {
        Category existing = categoryRepository.findById(command.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));

        if (command.parentId() != null && command.parentId().equals(command.id())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category cannot be its own parent");
        }

        if (command.parentId() != null && categoryRepository.findById(command.parentId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parent category not found");
        }

        // If slug is provided and different from existing, validate uniqueness
        String slug = existing.slug();
        if (command.slug() != null && !command.slug().isBlank() && !command.slug().equals(existing.slug())) {
            if (categoryRepository.existsBySlugGloballyAndIdNot(command.slug(), command.id())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Slug already exists");
            }
            slug = command.slug();
        }

        Category updated = new Category(
                existing.id(),
                command.parentId(),
                existing.organizationId(),
                command.nameFr(),
                command.nameAr(),
                command.nameEn(),
                slug,
                command.descriptionFr(),
                command.descriptionAr(),
                command.descriptionEn(),
                command.sortOrder(),
                command.active(),
                existing.deleted(),
                existing.createdAt(),
                existing.updatedAt()
        );

        return categoryRepository.save(updated);
    }
}