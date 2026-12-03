package com.b2bvista.backend.application.onboarding;

import com.b2bvista.backend.domain.model.User;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.clerk.ClerkMetadataService;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.mapper.OrganizationJpaMapper;
import com.b2bvista.backend.infrastructure.persistence.mapper.UserJpaMapper;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import com.b2bvista.backend.onboarding.api.OnboardingRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class CompleteOnboardingUseCaseTest {

    private final OrganizationJpaRepository organizationRepository = mock(OrganizationJpaRepository.class);
    private final UserJpaRepository userRepository = mock(UserJpaRepository.class);
    private final ClerkMetadataService clerkMetadataService = mock(ClerkMetadataService.class);
    private final CompleteOnboardingUseCase useCase = new CompleteOnboardingUseCase(
            organizationRepository,
            userRepository,
            new OrganizationJpaMapper(),
            new UserJpaMapper(),
            clerkMetadataService
    );

    @Test
    void createsSupplierOrganizationAndOwnerUserAtomically() {
        UUID organizationId = UUID.randomUUID();
        when(userRepository.findByClerkUserId("user_123")).thenReturn(Optional.empty());
        when(organizationRepository.findBySlug("cafe-du-maroc")).thenReturn(Optional.empty());
        when(organizationRepository.save(any(OrganizationJpaEntity.class))).thenAnswer(invocation -> {
            OrganizationJpaEntity organization = invocation.getArgument(0);
            organization.setId(organizationId);
            return organization;
        });
        when(userRepository.save(any(UserJpaEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User user = useCase.complete("user_123", request("  Café du Maroc  ", com.b2bvista.backend.onboarding.api.OrganizationType.SUPPLIER));

        ArgumentCaptor<OrganizationJpaEntity> organizationCaptor = ArgumentCaptor.forClass(OrganizationJpaEntity.class);
        ArgumentCaptor<UserJpaEntity> userCaptor = ArgumentCaptor.forClass(UserJpaEntity.class);
        verify(organizationRepository).save(organizationCaptor.capture());
        verify(userRepository).save(userCaptor.capture());

        assertThat(organizationCaptor.getValue().getType()).isEqualTo(OrganizationType.SUPPLIER);
        assertThat(organizationCaptor.getValue().getName()).isEqualTo("Café du Maroc");
        assertThat(organizationCaptor.getValue().getSlug()).isEqualTo("cafe-du-maroc");
        assertThat(organizationCaptor.getValue().getProfessionalEmail()).isEqualTo("contact@acme.test");
        assertThat(organizationCaptor.getValue().getIce()).isEqualTo("001234567890");
        assertThat(userCaptor.getValue().getClerkUserId()).isEqualTo("user_123");
        assertThat(userCaptor.getValue().getOrganization()).isSameAs(organizationCaptor.getValue());
        assertThat(userCaptor.getValue().getRole()).isEqualTo(UserRole.OWNER);
        assertThat(user.role()).isEqualTo(UserRole.OWNER);
        assertThat(user.organizationId()).isEqualTo(organizationId);
        verify(clerkMetadataService).updatePublicMetadata(
                org.mockito.ArgumentMatchers.eq(user),
                org.mockito.ArgumentMatchers.eq(OrganizationType.SUPPLIER),
                org.mockito.ArgumentMatchers.anyString()
        );
    }

    @Test
    void appendsSuffixWhenGeneratedSlugAlreadyExists() {
        when(userRepository.findByClerkUserId("user_123")).thenReturn(Optional.empty());
        when(organizationRepository.findBySlug("acme-supplies")).thenReturn(Optional.of(new OrganizationJpaEntity()));
        when(organizationRepository.findBySlug("acme-supplies-2")).thenReturn(Optional.empty());
        when(organizationRepository.save(any(OrganizationJpaEntity.class))).thenAnswer(invocation -> {
            OrganizationJpaEntity organization = invocation.getArgument(0);
            organization.setId(UUID.randomUUID());
            return organization;
        });
        when(userRepository.save(any(UserJpaEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        useCase.complete("user_123", request("Acme Supplies", com.b2bvista.backend.onboarding.api.OrganizationType.SUPPLIER));

        ArgumentCaptor<OrganizationJpaEntity> organizationCaptor = ArgumentCaptor.forClass(OrganizationJpaEntity.class);
        verify(organizationRepository).save(organizationCaptor.capture());
        assertThat(organizationCaptor.getValue().getSlug()).isEqualTo("acme-supplies-2");
    }

    @Test
    void rejectsAnAlreadyOnboardedUser() {
        when(userRepository.findByClerkUserId("user_123")).thenReturn(Optional.of(new UserJpaEntity()));

        assertThatThrownBy(() -> useCase.complete("user_123", request("Acme Supplies", com.b2bvista.backend.onboarding.api.OrganizationType.SUPPLIER)))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        verify(organizationRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void propagatesClerkFailureSoTheTransactionCanRollBack() {
        UUID organizationId = UUID.randomUUID();
        when(userRepository.findByClerkUserId("user_123")).thenReturn(Optional.empty());
        when(organizationRepository.findBySlug("acme-supplies")).thenReturn(Optional.empty());
        when(organizationRepository.save(any(OrganizationJpaEntity.class))).thenAnswer(invocation -> {
            OrganizationJpaEntity organization = invocation.getArgument(0);
            organization.setId(organizationId);
            return organization;
        });
        when(userRepository.save(any(UserJpaEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new IllegalStateException("Clerk unavailable"))
                .when(clerkMetadataService)
                .updatePublicMetadata(any(User.class), org.mockito.ArgumentMatchers.eq(OrganizationType.SUPPLIER), org.mockito.ArgumentMatchers.anyString());

        assertThatThrownBy(() -> useCase.complete("user_123", request("Acme Supplies", com.b2bvista.backend.onboarding.api.OrganizationType.SUPPLIER)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Clerk unavailable");
    }

    @Test
    void createsEstablishmentOrganizationAndOwnerUser() {
        UUID organizationId = UUID.randomUUID();
        when(userRepository.findByClerkUserId("user_456")).thenReturn(Optional.empty());
        when(organizationRepository.findBySlug("cafe-atlas")).thenReturn(Optional.empty());
        when(organizationRepository.save(any(OrganizationJpaEntity.class))).thenAnswer(invocation -> {
            OrganizationJpaEntity organization = invocation.getArgument(0);
            organization.setId(organizationId);
            return organization;
        });
        when(userRepository.save(any(UserJpaEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User user = useCase.complete("user_456", request("Café Atlas", com.b2bvista.backend.onboarding.api.OrganizationType.ESTABLISHMENT));

        ArgumentCaptor<OrganizationJpaEntity> organizationCaptor = ArgumentCaptor.forClass(OrganizationJpaEntity.class);
        verify(organizationRepository).save(organizationCaptor.capture());
        assertThat(organizationCaptor.getValue().getType()).isEqualTo(OrganizationType.ESTABLISHMENT);
        assertThat(user.role()).isEqualTo(UserRole.OWNER);
        assertThat(user.organizationId()).isEqualTo(organizationId);
        verify(clerkMetadataService).updatePublicMetadata(
                org.mockito.ArgumentMatchers.eq(user),
                org.mockito.ArgumentMatchers.eq(OrganizationType.ESTABLISHMENT),
                org.mockito.ArgumentMatchers.anyString()
        );
    }

    private OnboardingRequest request(String organizationName, com.b2bvista.backend.onboarding.api.OrganizationType organizationType) {
        OnboardingRequest request = new OnboardingRequest();
        request.setOrganizationName(organizationName);
        request.setOrganizationType(organizationType);
        request.setPhone("+33123456789");
        request.setProfessionalEmail("contact@acme.test");
        request.setIce("001234567890");
        request.setLogoUrl("https://res.cloudinary.com/demo/image/upload/logo.png");
        request.setBannerUrl("https://res.cloudinary.com/demo/image/upload/banner.png");
        return request;
    }
}
