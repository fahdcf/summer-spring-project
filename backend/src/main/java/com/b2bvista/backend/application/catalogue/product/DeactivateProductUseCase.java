package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@Transactional
public class DeactivateProductUseCase {

    private final ProductRepositoryPort productRepositoryPort;

    public DeactivateProductUseCase(ProductRepositoryPort productRepositoryPort) {
        this.productRepositoryPort = productRepositoryPort;
    }

    public void execute(UUID productId) {
        if (TenantContext.getTenantData() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tenant context is required");
        }
        if (!productRepositoryPort.deactivateById(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found or already inactive");
        }
    }
}
