package com.b2bvista.backend.infrastructure.storage;

import com.b2bvista.backend.application.port.out.ImageUpload;
import com.b2bvista.backend.application.port.out.StoredImage;
import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CloudinaryStorageAdapterTest {

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    @Test
    void storesImageUsingCloudinaryWhenConfigured() throws Exception {
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(), anyMap())).thenReturn(Map.of(
                "public_id", "b2b-vista/products/abc123.jpg",
                "secure_url", "https://res.cloudinary.com/demo/image/upload/b2b-vista/products/abc123.jpg"
        ));

        CloudinaryStorageAdapter adapter = new CloudinaryStorageAdapter(
                cloudinary,
                "cloudinary",
                5L * 1024L * 1024L,
                "b2b-vista/products",
                "demo",
                "key",
                "secret"
        );

        StoredImage storedImage = adapter.store(new ImageUpload(
                "photo.jpg",
                "image/jpeg",
                new byte[] {1, 2, 3}
        ));

        assertThat(storedImage.storageKey()).isEqualTo("b2b-vista/products/abc123.jpg");
        assertThat(storedImage.url()).isEqualTo("https://res.cloudinary.com/demo/image/upload/b2b-vista/products/abc123.jpg");
        verify(cloudinary).uploader();
        verify(uploader).upload(any(), anyMap());
    }

    @Test
    void usesStubModeWithoutCallingCloudinary() {
        CloudinaryStorageAdapter adapter = new CloudinaryStorageAdapter(
                cloudinary,
                "stub",
                5L * 1024L * 1024L,
                "b2b-vista/products",
                "",
                "",
                ""
        );

        StoredImage storedImage = adapter.store(new ImageUpload(
                "photo.webp",
                "image/webp",
                new byte[] {1, 2, 3}
        ));

        assertThat(storedImage.storageKey()).startsWith("b2b-vista/products/");
        assertThat(storedImage.url()).startsWith("https://stub.local/b2b-vista/products/");
        verify(cloudinary, never()).uploader();
    }

    @Test
    void rejectsUnsupportedFormatWithUnprocessableEntity() {
        CloudinaryStorageAdapter adapter = new CloudinaryStorageAdapter(
                cloudinary,
                "stub",
                5L * 1024L * 1024L,
                "b2b-vista/products",
                "",
                "",
                ""
        );

        assertThatThrownBy(() -> adapter.store(new ImageUpload(
                "photo.gif",
                "image/gif",
                new byte[] {1, 2, 3}
        )))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY));
    }

    @Test
    void rejectsOversizedFilesWithUnprocessableEntity() {
        CloudinaryStorageAdapter adapter = new CloudinaryStorageAdapter(
                cloudinary,
                "stub",
                3L,
                "b2b-vista/products",
                "",
                "",
                ""
        );

        assertThatThrownBy(() -> adapter.store(new ImageUpload(
                "photo.png",
                "image/png",
                new byte[] {1, 2, 3, 4}
        )))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY));
    }

    @Test
    void mapsCloudinaryFailuresToBadGateway() throws Exception {
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(), anyMap())).thenThrow(new RuntimeException("cloudinary down"));

        CloudinaryStorageAdapter adapter = new CloudinaryStorageAdapter(
                cloudinary,
                "cloudinary",
                5L * 1024L * 1024L,
                "b2b-vista/products",
                "demo",
                "key",
                "secret"
        );

        assertThatThrownBy(() -> adapter.store(new ImageUpload(
                "photo.png",
                "image/png",
                new byte[] {1, 2, 3}
        )))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_GATEWAY));
    }
}
