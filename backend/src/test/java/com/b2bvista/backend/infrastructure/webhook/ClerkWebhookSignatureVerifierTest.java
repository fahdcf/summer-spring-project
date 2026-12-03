package com.b2bvista.backend.infrastructure.webhook;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class ClerkWebhookSignatureVerifierTest {
    private final ClerkWebhookSignatureVerifier verifier = new ClerkWebhookSignatureVerifier();
    private final byte[] key = "test-only-key".getBytes(StandardCharsets.UTF_8);
    private final String secret = "whsec_" + Base64.getEncoder().encodeToString(key);
    private final String id = "msg_fixture";
    private final String json = "{\"type\":\"user.deleted\",\"data\":{\"id\":\"fixture_user\"}}";

    @Test
    void acceptsProviderFormatAndRejectsChangedBodyOrId() throws Exception {
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String signature = signature(timestamp);
        assertThat(verifier.verify(bytes(json), id, timestamp, "v1,broken " + signature, secret)).isTrue();
        assertThat(verifier.verify(bytes(json + " "), id, timestamp, signature, secret)).isFalse();
        assertThat(verifier.verify(bytes(json), "different", timestamp, signature, secret)).isFalse();
    }

    @Test
    void rejectsStaleSignaturesAndMissingSecret() throws Exception {
        String old = String.valueOf(Instant.now().minusSeconds(400).getEpochSecond());
        assertThat(verifier.verify(bytes(json), id, old, signature(old), secret)).isFalse();
        assertThat(verifier.verify(bytes(json), id, old, signature(old), "")).isFalse();
    }

    private String signature(String timestamp) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return "v1," + Base64.getEncoder().encodeToString(mac.doFinal(bytes(id + "." + timestamp + "." + json)));
    }

    private byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
