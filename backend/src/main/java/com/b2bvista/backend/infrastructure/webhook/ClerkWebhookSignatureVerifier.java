package com.b2bvista.backend.infrastructure.webhook;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public class ClerkWebhookSignatureVerifier {

    public boolean verify(String payload, String body, String timestamp, String signatureHeader, String secret) {
        if (payload == null || timestamp == null || signatureHeader == null || secret == null) {
            return false;
        }

        String expectedSignature = createSignatureHeader(timestamp, payload, secret);
        return constantTimeEquals(signatureHeader, expectedSignature);
    }

    public String createSignatureHeader(String timestamp, String payload, String secret) {
        try {
            String signedContent = "v1:" + timestamp + ":" + payload;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return "v1=" + HexFormat.of().formatHex(mac.doFinal(signedContent.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Failed to create Clerk webhook signature", e);
        }
    }

    private boolean constantTimeEquals(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        int diff = left.length() ^ right.length();
        for (int i = 0; i < Math.min(left.length(), right.length()); i++) {
            diff |= left.charAt(i) ^ right.charAt(i);
        }
        return diff == 0;
    }
}
