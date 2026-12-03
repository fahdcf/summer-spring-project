package com.b2bvista.backend.infrastructure.webhook;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

public class ClerkWebhookSignatureVerifier {
    public boolean verify(byte[] payload, String id, String timestamp, String signatures, String secret) {
        if (secret == null || !secret.startsWith("whsec_") || id.isBlank() || id.contains(".")) {
            return false;
        }
        try {
            long sentAt = Long.parseLong(timestamp);
            long now = Instant.now().getEpochSecond();
            if (sentAt < now - 300 || sentAt > now + 300) {
                return false;
            }
            byte[] key = Base64.getDecoder().decode(secret.substring("whsec_".length()));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update((id + "." + timestamp + ".").getBytes(StandardCharsets.UTF_8));
            byte[] expected = mac.doFinal(payload);
            for (String signature : signatures.split(" ")) {
                if (signature.startsWith("v1,") && matches(expected, signature.substring(3))) {
                    return true;
                }
            }
            return false;
        } catch (IllegalArgumentException | GeneralSecurityException exception) {
            return false;
        }
    }

    private boolean matches(byte[] expected, String encoded) {
        try {
            return MessageDigest.isEqual(expected, Base64.getDecoder().decode(encoded));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
