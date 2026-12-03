package com.b2bvista.backend.infrastructure.config;

import com.b2bvista.backend.infrastructure.webhook.ClerkWebhookSignatureVerifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClerkWebhookConfig {

    @Bean
    public ClerkWebhookSignatureVerifier clerkWebhookSignatureVerifier() {
        return new ClerkWebhookSignatureVerifier();
    }
}
