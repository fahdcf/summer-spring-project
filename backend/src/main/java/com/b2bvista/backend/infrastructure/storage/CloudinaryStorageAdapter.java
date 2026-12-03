package com.b2bvista.backend.infrastructure.storage;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.b2bvista.backend.application.port.out.ImageUpload;
import com.b2bvista.backend.application.port.out.ProductImageStoragePort;
import com.b2bvista.backend.application.port.out.StoredImage;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Service
@Profile("!test")
public class CloudinaryStorageAdapter implements ProductImageStoragePort {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryStorageAdapter.class);
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private final Cloudinary cloudinary;
    private final String mode;
    private final long maxFileSizeBytes;
    private final String folder;
    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;

    public CloudinaryStorageAdapter(
            Cloudinary cloudinary,
            @Value("${storage.image.mode:stub}") String mode,
            @Value("${storage.image.max-file-size-bytes:5242880}") long maxFileSizeBytes,
            @Value("${storage.image.folder:b2b-vista/products}") String folder,
            @Value("${cloudinary.cloud-name:}") String cloudName,
            @Value("${cloudinary.api-key:}") String apiKey,
            @Value("${cloudinary.api-secret:}") String apiSecret
    ) {
        this.cloudinary = cloudinary;
        this.mode = mode == null ? "stub" : mode.trim().toLowerCase(Locale.ROOT);
        this.maxFileSizeBytes = maxFileSizeBytes;
        this.folder = folder;
        this.cloudName = cloudName;
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
    }

    @Override
    public StoredImage store(ImageUpload upload) {
        validate(upload);

        String publicId = buildPublicId(upload.originalFilename());

        if (isStubMode()) {
            String url = stubUrl(publicId);
            log.info("Image uploaded in stub mode. publicId={}, url={}, sizeBytes={}",
                    publicId, url, upload.content().length);
            return new StoredImage(publicId, url);
        }

        ensureCloudinaryConfigured();

        try {
            Map<?, ?> result = cloudinary.uploader().upload(upload.content(), ObjectUtils.asMap(
                    "folder", folder,
                    "resource_type", "image",
                    "public_id", publicId,
                    "overwrite", false,
                    "unique_filename", false
            ));

            Object secureUrl = result.get("secure_url");
            Object cloudinaryPublicId = result.get("public_id");

            if (!(secureUrl instanceof String url) || url.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Cloudinary did not return a secure URL"
                );
            }

            String finalPublicId = cloudinaryPublicId instanceof String text && !text.isBlank() ? text : publicId;
            log.info("Image uploaded to Cloudinary successfully. publicId={}, url={}, sizeBytes={}",
                    finalPublicId, url, upload.content().length);

            return new StoredImage(finalPublicId, url);
        } catch (IOException | RuntimeException exception) {
            log.error("Failed to upload image. publicId={}", publicId, exception);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to upload image to Cloudinary",
                    exception
            );
        }
    }

    private void validate(ImageUpload upload) {
        if (upload == null || upload.content() == null || upload.content().length == 0) {
            throw validationError("An image file is required");
        }

        if (!ALLOWED_CONTENT_TYPES.contains(normalizeContentType(upload.contentType()))) {
            throw validationError("Only JPG, PNG and WebP images are supported");
        }

        if (upload.content().length > maxFileSizeBytes) {
            throw validationError("Image size must not exceed 5 MB");
        }
    }

    private ResponseStatusException validationError(String message) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }

    private void ensureCloudinaryConfigured() {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Cloudinary is not configured"
            );
        }
    }

    private boolean isStubMode() {
        return "stub".equals(mode);
    }

    private String buildPublicId(String originalFilename) {
        String extension = extractExtension(originalFilename);
        String suffix = UUID.randomUUID().toString();
        return extension.isBlank() ? folder + "/" + suffix : folder + "/" + suffix + "." + extension;
    }

    private String extractExtension(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "";
        }

        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == originalFilename.length() - 1) {
            return "";
        }

        return originalFilename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }

    private String stubUrl(String publicId) {
        return "https://stub.local/" + publicId;
    }

    private String normalizeContentType(String contentType) {
        return contentType == null ? "" : contentType.trim().toLowerCase(Locale.ROOT);
    }
}