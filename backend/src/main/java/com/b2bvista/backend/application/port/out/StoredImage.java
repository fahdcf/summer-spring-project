package com.b2bvista.backend.application.port.out;

public record StoredImage(
        String storageKey,
        String url
) {
}
