package com.b2bvista.backend.infrastructure.webhook;

import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/webhooks/clerk")
public class ClerkUserWebhookController {
    private final UserJpaRepository users;
    private final ClerkWebhookSignatureVerifier verifier;
    private final ObjectMapper json;
    private final String secret;

    public ClerkUserWebhookController(UserJpaRepository users, ClerkWebhookSignatureVerifier verifier,
                                      ObjectMapper json, @Value("${CLERK_WEBHOOK_SECRET:}") String secret) {
        this.users = users;
        this.verifier = verifier;
        this.json = json;
        this.secret = secret;
    }

    @PostMapping("/users")
    public ResponseEntity<Void> handleUserEvent(
            @RequestHeader("svix-id") String id,
            @RequestHeader("svix-timestamp") String timestamp,
            @RequestHeader("svix-signature") String signatures,
            @RequestBody byte[] payload
    ) {
        if (!verifier.verify(payload, id, timestamp, signatures, secret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        JsonNode event;
        try {
            event = json.readTree(payload);
        } catch (IllegalArgumentException | tools.jackson.core.JacksonException exception) {
            return ResponseEntity.badRequest().build();
        }
        // A Clerk user joins the application through onboarding after sign-up.
        if ("user.deleted".equals(event.path("type").asText())) {
            String userId = event.path("data").path("id").asText("");
            if (userId.isBlank()) {
                return ResponseEntity.badRequest().build();
            }
            users.findByClerkUserId(userId).filter(user -> !user.isDeleted()).ifPresent(user -> {
                user.setDeleted(true);
                user.setUpdatedAt(OffsetDateTime.now());
                users.save(user);
            });
        }
        return ResponseEntity.ok().build();
    }
}
