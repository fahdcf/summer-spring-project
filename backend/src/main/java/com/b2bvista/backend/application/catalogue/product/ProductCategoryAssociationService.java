package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.application.port.out.CategoryRepositoryPort;
import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
public class ProductCategoryAssociationService {

    private final ProductRepositoryPort productRepositoryPort;
    private final CategoryRepositoryPort categoryRepositoryPort;

    public ProductCategoryAssociationService(
            ProductRepositoryPort productRepositoryPort,
            CategoryRepositoryPort categoryRepositoryPort
    ) {
        this.productRepositoryPort = productRepositoryPort;
        this.categoryRepositoryPort = categoryRepositoryPort;
    }

    public void replaceCategories(UUID productId, List<UUID> desiredCategoryIds) {
        List<UUID> desired = normalizeIds(desiredCategoryIds);
        validateCategories(desired);

        List<UUID> current = productRepositoryPort.findCategoryIdsByProductId(productId);
        for (UUID categoryId : desired) {
            if (!current.contains(categoryId)) {
                productRepositoryPort.addCategoryToProduct(productId, categoryId);
            }
        }

        for (UUID categoryId : current) {
            if (!desired.contains(categoryId)) {
                productRepositoryPort.removeCategoryFromProduct(productId, categoryId);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<Category> findLocalizedCategories(UUID productId) {
        List<Category> categories = new ArrayList<>();
        for (UUID categoryId : productRepositoryPort.findCategoryIdsByProductId(productId)) {
            categoryRepositoryPort.findById(categoryId).ifPresent(categories::add);
        }

        categories.sort(Comparator
                .comparingInt(Category::sortOrder)
                .thenComparing(Category::nameFr, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        return List.copyOf(categories);
    }

    private void validateCategories(List<UUID> categoryIds) {
        for (UUID categoryId : categoryIds) {
            categoryRepositoryPort.findById(categoryId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Category not found: " + categoryId
                    ));
        }
    }

    private List<UUID> normalizeIds(List<UUID> ids) {
        if (ids == null) {
            return List.of();
        }
        return new LinkedHashSet<>(ids).stream()
                .filter(Objects::nonNull)
                .toList();
    }
}
