package com.b2bvista.backend.application.port.out;

public interface ProductImageStoragePort {

    StoredImage store(ImageUpload upload);
}
