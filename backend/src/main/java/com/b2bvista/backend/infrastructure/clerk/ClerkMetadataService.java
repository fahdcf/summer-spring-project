package com.b2bvista.backend.infrastructure.clerk;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient; // Standard Spring Jackson ObjectMapper
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.b2bvista.backend.domain.model.User;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class ClerkMetadataService {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String secretKey;
    private final String apiUrl;

    @Autowired 
    public ClerkMetadataService(
            // 1. Remove the ObjectMapper parameter from here
            @Value("${clerk.secret-key:}") String secretKey,
            @Value("${clerk.api-url:https://api.clerk.com}") String apiUrl
    ) {
        // 2. Instantiate new ObjectMapper() directly in the hand-off!
        this(HttpClient.newHttpClient(), new ObjectMapper(), secretKey, apiUrl);
    }

    ClerkMetadataService(HttpClient httpClient, ObjectMapper objectMapper, String secretKey, String apiUrl) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.secretKey = secretKey;
        this.apiUrl = apiUrl;
    }

    public void updatePublicMetadata(User user, OrganizationType organizationType, String organizationName) {
        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException("CLERK_SECRET_KEY must be configured");
        }

        Map<String, Object> payload = Map.of(
                "public_metadata", Map.of(
                        "organizationId", user.organizationId().toString(),
                        "organizationType", organizationType.name(),
                        "role", user.role().name(),
                        "organizationName", organizationName
                )
        );

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl + "/v1/users/" + user.clerkUserId() + "/metadata"))
                    .header("Authorization", "Bearer " + secretKey)
                    .header("Content-Type", "application/json")
                    .method("PATCH", HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Clerk metadata update failed with status " + response.statusCode());
            }
        }
        catch (IOException exception) {
            throw new IllegalStateException("Clerk metadata update failed", exception);
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Clerk metadata update was interrupted", exception);
        }
    }
}