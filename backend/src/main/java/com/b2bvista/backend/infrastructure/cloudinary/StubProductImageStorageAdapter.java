package com.b2bvista.backend.infrastructure.cloudinary;

import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.b2bvista.backend.application.port.out.ImageUpload;
import com.b2bvista.backend.application.port.out.ProductImageStoragePort;
import com.b2bvista.backend.application.port.out.StoredImage;

@Primary
@Component
@Profile({"test", "ci"})
@ConditionalOnProperty(name = "storage.stub", havingValue = "true", matchIfMissing = true)
public class StubProductImageStorageAdapter implements ProductImageStoragePort {

    private static final String STUB_URL = "https://placehold.co/600x400/png?text=stub_product_image";

    @Override
    public StoredImage store(ImageUpload upload) {
        String key = "stub_" + UUID.randomUUID();
        return new StoredImage(key, STUB_URL);
    }
}
