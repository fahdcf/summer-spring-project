package com.b2bvista.backend.infrastructure.webhook;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClerkWebhookSignatureVerifierTest {

    private final ClerkWebhookSignatureVerifier verifier = new ClerkWebhookSignatureVerifier();

    @Test
    void shouldAcceptValidSignature() {
        String payload = "{\"type\":\"user.created\"}";
        String secret = "whsec_test_secret";
        String timestamp = "1710000000";
        String signature = verifier.createSignatureHeader(timestamp, payload, secret);

        assertTrue(verifier.verify(payload, "msg_test", timestamp, signature, secret));
    }

    @Test
    void shouldRejectInvalidSignature() {
        String payload = "{\"type\":\"user.created\"}";
        String secret = "whsec_test_secret";
        String timestamp = "1710000000";
        String signature = verifier.createSignatureHeader(timestamp, payload, secret);

        assertFalse(verifier.verify(payload, "msg_test", timestamp, signature + "x", secret));
    }
}
