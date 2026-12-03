package com.b2bvista.backend.application.catalogue;

import com.b2bvista.backend.application.port.out.CategoryRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateCategoryUseCaseTest {

    @Mock
    private CategoryRepositoryPort categoryRepositoryPort;

    private UpdateCategoryUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new UpdateCategoryUseCase(categoryRepositoryPort);
    }

    @Test
    void execute_validCommand_updatesCategory() {
        UUID id = UUID.randomUUID();
        Category existing = new Category(
                id, null, null, "Old", "قديم", "Old",
                "old", "Desc", "Desc", "Desc", 0, true, false, null, null
        );

         UpdateCategoryCommand command = new UpdateCategoryCommand(
                 id, "New", "جديد", "New", "new",
                 "Desc", "Desc", "Desc", null, 1, true
         );

        when(categoryRepositoryPort.findById(id)).thenReturn(Optional.of(existing));
        when(categoryRepositoryPort.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Category result = useCase.execute(command);

        assertThat(result.nameFr()).isEqualTo("New");
        assertThat(result.sortOrder()).isEqualTo(1);
        verify(categoryRepositoryPort).save(any(Category.class));
    }

    @Test
    void execute_categoryNotFound_throwsException() {
        UUID id = UUID.randomUUID();
         UpdateCategoryCommand command = new UpdateCategoryCommand(
                 id, "New", "جديد", "New", null,
                 null, null, null, null, 0, true
         );

        when(categoryRepositoryPort.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Category not found");
    }

    @Test
    void execute_selfAsParent_throwsException() {
        UUID id = UUID.randomUUID();
        Category existing = new Category(
                id, null, null, "Name", "اسم", "Name",
                "name", null, null, null, 0, true, false, null, null
        );

         UpdateCategoryCommand command = new UpdateCategoryCommand(
                 id, "Name", "اسم", "Name", null,
                 null, null, null, id, 0, true
         );

        when(categoryRepositoryPort.findById(id)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Category cannot be its own parent");
    }
}