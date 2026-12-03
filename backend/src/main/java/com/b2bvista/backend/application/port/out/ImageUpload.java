package com.b2bvista.backend.application.port.out;

public record ImageUpload(
        String originalFilename,
        String contentType,
        byte[] content
) {
}
