package com.b2bvista.backend.application.catalogue;

import com.b2bvista.backend.application.port.out.CategoryRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DeleteCategoryUseCaseTest {

    @Mock
    private CategoryRepositoryPort categoryRepositoryPort;

    private DeleteCategoryUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new DeleteCategoryUseCase(categoryRepositoryPort);
    }

    @Test
    void execute_categoryWithChildren_softDeletesCategoryAndChildren() {
        UUID parentId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();

        Category parent = new Category(
                parentId, null, null, "Parent", "والد", "Parent",
                "parent", null, null, null, 0, true, false, null, null
        );
        Category child = new Category(
                childId, parentId, null, "Child", "طفل", "Child",
                "child", null, null, null, 0, true, false, null, null
        );

        when(categoryRepositoryPort.findById(parentId)).thenReturn(Optional.of(parent));
        when(categoryRepositoryPort.findChildren(parentId)).thenReturn(List.of(child));
        when(categoryRepositoryPort.existsByParentIdAndDeletedFalse(parentId)).thenReturn(true);

        useCase.execute(parentId);

        verify(categoryRepositoryPort).save(any(Category.class));
    }

    @Test
    void execute_categoryNotFound_throwsException() {
        UUID id = UUID.randomUUID();
        when(categoryRepositoryPort.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(id))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Category not found");
    }

    @Test
    void execute_alreadyDeleted_throwsException() {
        UUID id = UUID.randomUUID();
        Category deletedCategory = new Category(
                id, null, null, "Deleted", "محذوف", "Deleted",
                "deleted", "Desc", "Desc", "Desc", 0, false, true, null, null
        );

        when(categoryRepositoryPort.findById(id)).thenReturn(Optional.of(deletedCategory));

        assertThatThrownBy(() -> useCase.execute(id))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Category not found");
    }
}