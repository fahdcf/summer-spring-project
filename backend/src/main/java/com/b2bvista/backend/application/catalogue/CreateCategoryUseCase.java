package com.b2bvista.backend.application.catalogue;

import com.b2bvista.backend.application.port.out.CategoryRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class CreateCategoryUseCase {

    private final CategoryRepositoryPort categoryRepository;
    private final SlugGenerator slugGenerator;

    public CreateCategoryUseCase(CategoryRepositoryPort categoryRepository, SlugGenerator slugGenerator) {
        this.categoryRepository = categoryRepository;
        this.slugGenerator = slugGenerator;
    }

    public Category execute(CreateCategoryCommand command) {
        if (command.nameFr() == null || command.nameFr().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "French name must not be blank");
        }
        if (command.sortOrder() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sort order must not be negative");
        }
        if (command.parentId() != null && categoryRepository.findById(command.parentId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parent category not found");
        }

        String slug = slugGenerator.generateUnique(command.nameFr(), categoryRepository::existsBySlugGlobally);

        Category category = new Category(
                null,
                command.parentId(),
                command.organizationId(),
                command.nameFr(),
                command.nameAr(),
                command.nameEn(),
                slug,
                command.descriptionFr(),
                command.descriptionAr(),
                command.descriptionEn(),
                command.sortOrder(),
                true,
                false,
                null,
                null
        );

        return categoryRepository.save(category);
    }
}