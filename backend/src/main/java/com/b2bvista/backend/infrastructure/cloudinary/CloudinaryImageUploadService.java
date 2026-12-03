package com.b2bvista.backend.infrastructure.cloudinary;

import java.io.IOException;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.b2bvista.backend.application.port.out.ImageUpload;
import com.b2bvista.backend.application.port.out.ProductImageStoragePort;

@Service
public class CloudinaryImageUploadService {

    private final ProductImageStoragePort storagePort;

    public CloudinaryImageUploadService(ProductImageStoragePort storagePort) {
        this.storagePort = storagePort;
    }

    public String upload(MultipartFile file) {
        try {
            return storagePort.store(new ImageUpload(
                    file != null ? file.getOriginalFilename() : null,
                    file != null ? file.getContentType() : null,
                    file != null ? file.getBytes() : null
            )).url();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read uploaded image", exception);
        }
    }
}