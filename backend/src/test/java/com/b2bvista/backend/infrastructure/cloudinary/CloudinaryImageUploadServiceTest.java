package com.b2bvista.backend.infrastructure.cloudinary;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.b2bvista.backend.application.port.out.ImageUpload;
import com.b2bvista.backend.application.port.out.ProductImageStoragePort;
import com.b2bvista.backend.application.port.out.StoredImage;

@ExtendWith(MockitoExtension.class)
class CloudinaryImageUploadServiceTest {

    @Mock
    private ProductImageStoragePort storagePort;

    @InjectMocks
    private CloudinaryImageUploadService service;

    @Test
    @DisplayName("Should delegate image storage to ProductImageStoragePort and return uploaded image URL")
    void shouldDelegateStorageToPortAndReturnUrl() {
        MockMultipartFile file = new MockMultipartFile("file", "test.png", "image/png", "content".getBytes());
        String expectedUrl = "https://res.cloudinary.com/demo/image/upload/sample.jpg";

        StoredImage storedImage = Mockito.mock(StoredImage.class);
        when(storedImage.url()).thenReturn(expectedUrl);
        when(storagePort.store(any(ImageUpload.class))).thenReturn(storedImage);

        String result = service.upload(file);

        assertThat(result).isEqualTo(expectedUrl);

        ArgumentCaptor<ImageUpload> captor = ArgumentCaptor.forClass(ImageUpload.class);
        verify(storagePort).store(captor.capture());
        ImageUpload upload = captor.getValue();
        assertThat(upload.originalFilename()).isEqualTo("test.png");
        assertThat(upload.contentType()).isEqualTo("image/png");
        assertThat(upload.content()).isEqualTo("content".getBytes());
    }

    @Test
    @DisplayName("Should throw IllegalStateException when IOException occurs while reading multipart file")
    void shouldThrowIllegalStateExceptionOnIOException() {
        MockMultipartFile file = new MockMultipartFile("file", "test.png", "image/png", "content".getBytes()) {
            @Override
            public byte[] getBytes() throws IOException {
                throw new IOException("Disk read error");
            }
        };

        assertThatThrownBy(() -> service.upload(file))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Unable to read uploaded image");
    }
}