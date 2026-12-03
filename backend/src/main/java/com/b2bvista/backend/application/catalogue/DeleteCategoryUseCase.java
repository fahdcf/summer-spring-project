package com.b2bvista.backend.application.catalogue;

import com.b2bvista.backend.application.port.out.CategoryRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@Transactional
public class DeleteCategoryUseCase {

    private final CategoryRepositoryPort categoryRepositoryPort;

    public DeleteCategoryUseCase(CategoryRepositoryPort categoryRepositoryPort) {
        this.categoryRepositoryPort = categoryRepositoryPort;
    }

    public void execute(UUID id) {
        Category existingCategory = categoryRepositoryPort.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));

        if (existingCategory.deleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found");
        }

        Category deletedCategory = new Category(
                existingCategory.id(),
                existingCategory.parentId(),
                existingCategory.organizationId(),
                existingCategory.nameFr(),
                existingCategory.nameAr(),
                existingCategory.nameEn(),
                existingCategory.slug(),
                existingCategory.descriptionFr(),
                existingCategory.descriptionAr(),
                existingCategory.descriptionEn(),
                existingCategory.sortOrder(),
                existingCategory.active(),
                true,
                existingCategory.createdAt(),
                null
        );

        categoryRepositoryPort.save(deletedCategory);
    }
}