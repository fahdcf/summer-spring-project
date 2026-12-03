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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateCategoryUseCaseTest {

    @Mock
    private CategoryRepositoryPort categoryRepositoryPort;

    @Mock
    private SlugGenerator slugGenerator;

    private CreateCategoryUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CreateCategoryUseCase(categoryRepositoryPort, slugGenerator);
    }

    @Test
    void execute_validCommand_createsCategory() {
        CreateCategoryCommand command = new CreateCategoryCommand(
                "Électronique", "إلكترونيات", "Electronics",
                "Desc FR", "Desc AR", "Desc EN",
                null, null, 0
        );

        when(slugGenerator.generateUnique(anyString(), any())).thenReturn("electronics");
        when(categoryRepositoryPort.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Category result = useCase.execute(command);

        assertThat(result.nameFr()).isEqualTo("Électronique");
        assertThat(result.slug()).isEqualTo("electronics");
        verify(categoryRepositoryPort).save(any(Category.class));
    }

    @Test
    void execute_withParentId_validatesParentExists() {
        UUID parentId = UUID.randomUUID();
        Category parent = new Category(
                parentId, null, null, "Parent", "والد", "Parent",
                "parent", null, null, null, 0, true, false, null, null
        );

        CreateCategoryCommand command = new CreateCategoryCommand(
                "Sub", "فرعي", "Sub",
                null, null, null,
                parentId, null, 1
        );

        when(categoryRepositoryPort.findById(parentId)).thenReturn(Optional.of(parent));
        when(slugGenerator.generateUnique(anyString(), any())).thenReturn("sub");
        when(categoryRepositoryPort.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Category result = useCase.execute(command);

        assertThat(result.parentId()).isEqualTo(parentId);
    }

    @Test
    void execute_parentNotFound_throwsException() {
        UUID parentId = UUID.randomUUID();
        CreateCategoryCommand command = new CreateCategoryCommand(
                "Sub", "فرعي", "Sub",
                null, null, null,
                parentId, null, 1
        );

        when(categoryRepositoryPort.findById(parentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Parent category not found");
    }

    @Test
    void execute_blankName_throwsException() {
        CreateCategoryCommand command = new CreateCategoryCommand(
                "  ", "إلكترونيات", "Electronics",
                null, null, null,
                null, null, 0
        );

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("French name must not be blank");
    }

    @Test
    void execute_negativeSortOrder_throwsException() {
        CreateCategoryCommand command = new CreateCategoryCommand(
                "Name", "اسم", "Name",
                null, null, null,
                null, null, -1
        );

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Sort order must not be negative");
    }
}