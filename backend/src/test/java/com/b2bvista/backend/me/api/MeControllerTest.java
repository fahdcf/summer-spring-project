package com.b2bvista.backend.me.api;

import com.b2bvista.backend.application.user.UpdatePreferredLocaleUseCase;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeControllerTest {

    private final UserJpaRepository userRepository = mock(UserJpaRepository.class);
    private final UpdatePreferredLocaleUseCase updatePreferredLocaleUseCase = mock(UpdatePreferredLocaleUseCase.class);
    private final MeController controller = new MeController(userRepository, updatePreferredLocaleUseCase);

    @Test
    void returnsCurrentUserProfileWhenUserIsOnboarded() {
        OrganizationJpaEntity organization = new OrganizationJpaEntity();
        organization.setId(UUID.randomUUID());
        organization.setType(OrganizationType.SUPPLIER);
        organization.setName("Acme Supplies");
        organization.setSlug("acme-supplies");
        organization.setStatus(OrganizationStatus.ACTIVE);

        UserJpaEntity user = new UserJpaEntity();
        user.setClerkUserId("user_123");
        user.setOrganization(organization);
        user.setRole(UserRole.OWNER);
        user.setPreferredLocale("en");
        user.setStatus(UserStatus.ACTIVE);
        user.setDeleted(false);

        when(userRepository.findByClerkUserId("user_123")).thenReturn(Optional.of(user));

        var response = controller.getCurrentUser(clerkJwt("user_123"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isInstanceOf(MeController.MeResponse.class);

        MeController.MeResponse body = (MeController.MeResponse) response.getBody();
        assertThat(body.role()).isEqualTo("OWNER");
        assertThat(body.organizationId()).isEqualTo(organization.getId());
        assertThat(body.organizationType()).isEqualTo("SUPPLIER");
        assertThat(body.organizationName()).isEqualTo("Acme Supplies");
        assertThat(body.preferredLocale()).isEqualTo("en");
    }

    @Test
    void returnsOnboardingRequiredWhenUserDoesNotExistYet() {
        when(userRepository.findByClerkUserId("user_missing")).thenReturn(Optional.empty());

        var response = controller.getCurrentUser(clerkJwt("user_missing"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isInstanceOf(MeController.MeErrorResponse.class);

        MeController.MeErrorResponse body = (MeController.MeErrorResponse) response.getBody();
        assertThat(body.code()).isEqualTo("ONBOARDING_REQUIRED");
        assertThat(body.message()).isEqualTo("Onboarding required");
    }

    private Jwt clerkJwt(String subject) {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(subject)
                .build();
    }
}
