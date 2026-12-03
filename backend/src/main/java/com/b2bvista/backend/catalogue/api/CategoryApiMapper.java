package com.b2bvista.backend.catalogue.api;

import com.b2bvista.backend.application.catalogue.CreateCategoryCommand;
import com.b2bvista.backend.application.catalogue.UpdateCategoryCommand;
import com.b2bvista.backend.domain.model.Category;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class CategoryApiMapper {

    public CreateCategoryCommand toCreateCommand(CreateCategoryRequest request) {
        return toCreateCommand(request, null);
    }

    public CreateCategoryCommand toCreateCommand(CreateCategoryRequest request, UUID organizationId) {
        return new CreateCategoryCommand(
                request.nameFr(),
                request.nameAr(),
                request.nameEn(),
                request.descriptionFr(),
                request.descriptionAr(),
                request.descriptionEn(),
                request.parentId(),
                organizationId,
                request.sortOrder()
        );
    }

    public UpdateCategoryCommand toUpdateCommand(UUID categoryId, UpdateCategoryRequest request) {
        return new UpdateCategoryCommand(
                categoryId,
                request.nameFr(),
                request.nameAr(),
                request.nameEn(),
                request.slug(),
                request.descriptionFr(),
                request.descriptionAr(),
                request.descriptionEn(),
                request.parentId(),
                request.sortOrder(),
                request.active()
        );
    }

    public CategoryResponse toResponse(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryResponse(
                category.id(),
                category.nameFr(),
                category.nameAr(),
                category.nameEn(),
                category.slug(),
                category.descriptionFr(),
                category.descriptionAr(),
                category.descriptionEn(),
                category.parentId(),
                category.organizationId(),
                category.active(),
                category.sortOrder(),
                category.createdAt(),
                category.updatedAt()
        );
    }

    public List<CategoryResponse> toResponseList(List<Category> categories) {
        if (categories == null) {
            return List.of();
        }
        return categories.stream()
                .map(this::toResponse)
                .toList();
    }
}