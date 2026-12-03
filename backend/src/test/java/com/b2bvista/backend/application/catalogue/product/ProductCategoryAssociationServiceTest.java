package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.application.port.out.CategoryRepositoryPort;
import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductCategoryAssociationServiceTest {

    @Mock
    private ProductRepositoryPort productRepositoryPort;

    @Mock
    private CategoryRepositoryPort categoryRepositoryPort;

    @Test
    void replaceCategoriesUsesReplaceSetStrategy() {
        ProductCategoryAssociationService service = new ProductCategoryAssociationService(
                productRepositoryPort,
                categoryRepositoryPort
        );

        UUID productId = UUID.randomUUID();
        UUID categoryA = UUID.randomUUID();
        UUID categoryB = UUID.randomUUID();
        UUID categoryC = UUID.randomUUID();

        when(categoryRepositoryPort.findById(categoryB)).thenReturn(Optional.of(category(categoryB, "B", 1)));
        when(categoryRepositoryPort.findById(categoryC)).thenReturn(Optional.of(category(categoryC, "C", 2)));
        when(productRepositoryPort.findCategoryIdsByProductId(productId)).thenReturn(List.of(categoryA, categoryB));

        service.replaceCategories(productId, List.of(categoryB, categoryB, categoryC));

        verify(productRepositoryPort).findCategoryIdsByProductId(productId);
        verify(productRepositoryPort).addCategoryToProduct(productId, categoryC);
        verify(productRepositoryPort).removeCategoryFromProduct(productId, categoryA);
    }

    @Test
    void replaceCategoriesRejectsUnknownCategory() {
        ProductCategoryAssociationService service = new ProductCategoryAssociationService(
                productRepositoryPort,
                categoryRepositoryPort
        );

        UUID productId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        when(categoryRepositoryPort.findById(categoryId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.replaceCategories(productId, List.of(categoryId)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Category not found");
    }

    @Test
    void findLocalizedCategoriesReturnsSortedCategories() {
        ProductCategoryAssociationService service = new ProductCategoryAssociationService(
                productRepositoryPort,
                categoryRepositoryPort
        );

        UUID productId = UUID.randomUUID();
        UUID categoryA = UUID.randomUUID();
        UUID categoryB = UUID.randomUUID();

        when(productRepositoryPort.findCategoryIdsByProductId(productId)).thenReturn(List.of(categoryA, categoryB));
        when(categoryRepositoryPort.findById(categoryA)).thenReturn(Optional.of(category(categoryA, "Bananas", 2)));
        when(categoryRepositoryPort.findById(categoryB)).thenReturn(Optional.of(category(categoryB, "Apricots", 1)));

        List<Category> categories = service.findLocalizedCategories(productId);

        assertThat(categories).extracting(Category::id).containsExactly(categoryB, categoryA);
    }

    @Test
    void replaceCategoriesTreatsNullDesiredListAsEmptySet() {
        ProductCategoryAssociationService service = new ProductCategoryAssociationService(
                productRepositoryPort,
                categoryRepositoryPort
        );

        UUID productId = UUID.randomUUID();
        UUID currentCategory = UUID.randomUUID();
        when(productRepositoryPort.findCategoryIdsByProductId(productId)).thenReturn(List.of(currentCategory));

        service.replaceCategories(productId, null);

        verify(productRepositoryPort).removeCategoryFromProduct(productId, currentCategory);
    }

    private Category category(UUID id, String nameFr, int sortOrder) {
        return new Category(
                id,
                null,
                null,
                nameFr,
                "AR " + nameFr,
                "EN " + nameFr,
                "slug-" + nameFr.toLowerCase(),
                "Desc FR",
                "Desc AR",
                "Desc EN",
                sortOrder,
                true,
                false,
                OffsetDateTime.parse("2026-07-21T10:00:00Z"),
                OffsetDateTime.parse("2026-07-21T10:00:00Z")
        );
    }
}