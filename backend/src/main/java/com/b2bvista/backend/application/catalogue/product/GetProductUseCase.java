package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.domain.model.Product;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class GetProductUseCase {

    private final ProductRepositoryPort productRepositoryPort;
    private final ProductCategoryAssociationService productCategoryAssociationService;

    public GetProductUseCase(
            ProductRepositoryPort productRepositoryPort,
            ProductCategoryAssociationService productCategoryAssociationService
    ) {
        this.productRepositoryPort = productRepositoryPort;
        this.productCategoryAssociationService = productCategoryAssociationService;
    }

    public ProductDetails execute(UUID productId) {
        Product product = productRepositoryPort.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        return new ProductDetails(
                product,
                productRepositoryPort.findLocalizationsByProductId(productId),
                productRepositoryPort.findCategoryIdsByProductId(productId),
                productCategoryAssociationService.findLocalizedCategories(productId)
        );
    }
}
