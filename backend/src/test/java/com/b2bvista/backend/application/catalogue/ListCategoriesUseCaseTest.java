package com.b2bvista.backend.application.catalogue;

import com.b2bvista.backend.application.port.out.CategoryRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListCategoriesUseCaseTest {

    @Mock
    private CategoryRepositoryPort categoryRepositoryPort;

    private ListCategoriesUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ListCategoriesUseCase(categoryRepositoryPort);
    }

    @Test
    void execute_returnsCategories() {
        Category root1 = new Category(
                UUID.randomUUID(), null, null, "Root1", "جذر1", "Root1",
                "root1", null, null, null, 0, true, false, null, null
        );
        Category root2 = new Category(
                UUID.randomUUID(), null, null, "Root2", "جذر2", "Root2",
                "root2", null, null, null, 1, true, false, null, null
        );

        when(categoryRepositoryPort.findAll()).thenReturn(List.of(root1, root2));

        List<Category> result = useCase.execute();

        assertThat(result).hasSize(2);
        verify(categoryRepositoryPort).findAll();
    }
}