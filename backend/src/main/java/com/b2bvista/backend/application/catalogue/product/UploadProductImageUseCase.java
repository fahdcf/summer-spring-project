package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.application.port.out.ImageUpload;
import com.b2bvista.backend.application.port.out.ProductImageStoragePort;
import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.application.port.out.StoredImage;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.UUID;

@Service
@Transactional
public class UploadProductImageUseCase {

    private final ProductRepositoryPort productRepositoryPort;
    private final ProductImageStoragePort productImageStoragePort;

    public UploadProductImageUseCase(
            ProductRepositoryPort productRepositoryPort,
            ProductImageStoragePort productImageStoragePort
    ) {
        this.productRepositoryPort = productRepositoryPort;
        this.productImageStoragePort = productImageStoragePort;
    }

    public ProductImageResult execute(UUID productId, MultipartFile file) {
        if (TenantContext.getTenantData() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tenant context is required");
        }

        if (file == null || file.isEmpty()) {
            productRepositoryPort.updateImageUrl(productId, null);
            return new ProductImageResult(productId, null);
        }

        StoredImage storedImage = productImageStoragePort.store(toImageUpload(file));
        productRepositoryPort.updateImageUrl(productId, storedImage.url());
        return new ProductImageResult(productId, storedImage.url());
    }

    private ImageUpload toImageUpload(MultipartFile file) {
        try {
            return new ImageUpload(file.getOriginalFilename(), file.getContentType(), file.getBytes());
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read image file", exception);
        }
    }
}
