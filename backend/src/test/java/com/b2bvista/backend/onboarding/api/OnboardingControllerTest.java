package com.b2bvista.backend.onboarding.api;

import com.b2bvista.backend.application.onboarding.CompleteOnboardingUseCase;
import com.b2bvista.backend.domain.model.User;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OnboardingControllerTest {

    private final CompleteOnboardingUseCase completeOnboardingUseCase = mock(CompleteOnboardingUseCase.class);
    private final OnboardingController controller = new OnboardingController(completeOnboardingUseCase);

    @Test
    void completesOnboardingForAuthenticatedClerkUser() {
        OnboardingRequest request = request();
        User user = new User(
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
        when(completeOnboardingUseCase.complete("user_123", request)).thenReturn(user);

        ResponseEntity<User> response = controller.complete(jwt("user_123"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isSameAs(user);
        verify(completeOnboardingUseCase).complete("user_123", request);
    }

    private OnboardingRequest request() {
        OnboardingRequest request = new OnboardingRequest();
        request.setOrganizationName("Acme Supplies");
        request.setOrganizationType(OrganizationType.SUPPLIER);
        request.setPhone("+33123456789");
        request.setProfessionalEmail("contact@acme.test");
        request.setIce("001234567890");
        return request;
    }

    private Jwt jwt(String subject) {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(subject)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
    }
}
