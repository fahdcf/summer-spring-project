package com.b2bvista.backend.application.catalogue;

import com.b2bvista.backend.application.port.out.CategoryRepositoryPort;
import com.b2bvista.backend.domain.model.Category;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ListCategoriesUseCase {

    private final CategoryRepositoryPort categoryRepositoryPort;

    public ListCategoriesUseCase(CategoryRepositoryPort categoryRepositoryPort) {
        this.categoryRepositoryPort = categoryRepositoryPort;
    }

    public List<Category> execute() {
        return categoryRepositoryPort.findAll();
    }
}
