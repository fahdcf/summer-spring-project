package com.b2bvista.backend.infrastructure.webhook;

import java.time.OffsetDateTime;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;

import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/webhooks/clerk")
public class ClerkUserWebhookController {

    private final UserJpaRepository userRepository;
    private final ClerkWebhookSignatureVerifier signatureVerifier;
    private final ObjectMapper objectMapper;

    public ClerkUserWebhookController(
            UserJpaRepository userRepository,
            ClerkWebhookSignatureVerifier signatureVerifier,
            ObjectMapper objectMapper
    ) {
        this.userRepository = userRepository;
        this.signatureVerifier = signatureVerifier;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/users")
    public ResponseEntity<Void> handleUserEvent(
            @RequestHeader("svix-id") String svixId,
            @RequestHeader("svix-timestamp") String svixTimestamp,
            @RequestHeader("svix-signature") String svixSignature,
            @RequestBody String payload
    ) {
        String secret = System.getenv("CLERK_WEBHOOK_SECRET");
        if (secret == null || secret.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        boolean isValid = signatureVerifier.verify(payload, payload, svixTimestamp, svixSignature, secret);
        if (!isValid) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Map<String, Object> event = new java.util.HashMap<>();
        try {
            event = objectMapper.readValue(payload, Map.class);
        } catch (Exception ignored) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        String type = (String) event.get("type");
        Map<String, Object> data = (Map<String, Object>) event.get("data");
        if (data == null) {
            return ResponseEntity.badRequest().build();
        }

        String clerkUserId = (String) data.get("id");
        if (clerkUserId == null) {
            return ResponseEntity.badRequest().build();
        }

        switch (type) {
            // The onboarding use case creates the application user together
            // with its first organization. Creating a default organization
            // here would incorrectly make a new Clerk account look onboarded.
            case "user.created", "user.updated" -> {
            }
            case "user.deleted" -> deleteUser(clerkUserId);
            default -> {
                return ResponseEntity.ok().build();
            }
        }

        return ResponseEntity.ok().build();
    }

    private void deleteUser(String clerkUserId) {
        userRepository.findByClerkUserId(clerkUserId).ifPresent(user -> {
            user.setDeleted(true);
            user.setUpdatedAt(OffsetDateTime.now());
            userRepository.save(user);
        });
    }
}
