package com.b2bvista.backend.infrastructure.clerk;

import com.b2bvista.backend.domain.model.User;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClerkMetadataServiceTest {

    private final HttpClient httpClient = mock(HttpClient.class);
    private final ClerkMetadataService service = new ClerkMetadataService(
            httpClient,
            new ObjectMapper(),
            "sk_test_123",
            "https://clerk.example.test"
    );

    @Test
    void updatesPublicMetadataThroughClerkBackendApi() throws Exception {
        HttpResponse<Void> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        service.updatePublicMetadata(user(), OrganizationType.SUPPLIER, "Acme Supplies");

        var requestCaptor = org.mockito.ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(requestCaptor.capture(), any(HttpResponse.BodyHandler.class));
        HttpRequest request = requestCaptor.getValue();
        assertThat(request.method()).isEqualTo("PATCH");
        assertThat(request.uri().toString()).isEqualTo("https://clerk.example.test/v1/users/user_123/metadata");
        assertThat(request.headers().firstValue("Authorization")).contains("Bearer sk_test_123");
        assertThat(request.headers().firstValue("Content-Type")).contains("application/json");
        assertThat(request.bodyPublisher().orElseThrow().contentLength()).isGreaterThan(0);
    }

    @Test
    void rejectsMissingSecretKeyBeforeCallingClerk() throws Exception {
        ClerkMetadataService serviceWithoutSecret = new ClerkMetadataService(
                httpClient,
                new ObjectMapper(),
                " ",
                "https://clerk.example.test"
        );

        assertThatThrownBy(() -> serviceWithoutSecret.updatePublicMetadata(user(), OrganizationType.SUPPLIER, "Acme Supplies"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("CLERK_SECRET_KEY must be configured");

        verify(httpClient, never()).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @Test
    void propagatesClerkErrorResponses() throws Exception {
        HttpResponse<Void> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(500);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        assertThatThrownBy(() -> service.updatePublicMetadata(user(), OrganizationType.SUPPLIER, "Acme Supplies"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Clerk metadata update failed with status 500");
    }

    private User user() {
        return new User(
                UUID.randomUUID(),
                "user_123",
                UUID.randomUUID(),
                UserRole.OWNER,
                "fr",
                UserStatus.ACTIVE,
                false,
                null,
                null
        );
    }
}
