package com.b2bvista.backend.application.onboarding;

import com.b2bvista.backend.domain.model.Organization;
import com.b2bvista.backend.domain.model.User;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.clerk.ClerkMetadataService;
import com.b2bvista.backend.infrastructure.persistence.mapper.OrganizationJpaMapper;
import com.b2bvista.backend.infrastructure.persistence.mapper.UserJpaMapper;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import com.b2bvista.backend.onboarding.api.OnboardingRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;

@Service
@Transactional
public class CompleteOnboardingUseCase {

    private final OrganizationJpaRepository organizationRepository;
    private final UserJpaRepository userRepository;
    private final OrganizationJpaMapper organizationMapper;
    private final UserJpaMapper userMapper;
    private final ClerkMetadataService clerkMetadataService;

    public CompleteOnboardingUseCase(
            OrganizationJpaRepository organizationRepository,
            UserJpaRepository userRepository,
            OrganizationJpaMapper organizationMapper,
            UserJpaMapper userMapper,
            ClerkMetadataService clerkMetadataService
    ) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.organizationMapper = organizationMapper;
        this.userMapper = userMapper;
        this.clerkMetadataService = clerkMetadataService;
    }

    public User complete(String clerkUserId, OnboardingRequest request) {
        UserJpaEntity existingUser = userRepository.findByClerkUserId(clerkUserId).orElse(null);
        if (existingUser != null && !hasPlaceholderOrganization(existingUser)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User has already completed onboarding");
        }

        OrganizationType organizationType = OrganizationType.valueOf(request.getOrganizationType().name());

        Organization organization = new Organization(
                null,
                organizationType,
                request.getOrganizationName().trim(),
                nextAvailableSlug(request.getOrganizationName()),
                request.getLogoUrl(),
                request.getBannerUrl(),
                request.getProfessionalEmail().trim(),
                request.getIce().trim(),
                null,
                request.getPhone().trim(),
                OrganizationStatus.ACTIVE,
                false,
                null,
                null
        );
        OrganizationJpaEntity organizationEntity = organizationRepository.save(organizationMapper.toEntity(organization));

        UserJpaEntity userEntity = existingUser == null
                ? userMapper.toEntity(new User(
                        null,
                        clerkUserId,
                        organizationEntity.getId(),
                        UserRole.OWNER,
                        "fr",
                        UserStatus.ACTIVE,
                        false,
                        null,
                        null
                ), organizationEntity)
                : existingUser;

        userEntity.setOrganization(organizationEntity);
        userEntity.setRole(UserRole.OWNER);
        userEntity.setStatus(UserStatus.ACTIVE);
        userEntity.setDeleted(false);

        User savedUser = userMapper.toDomain(userRepository.save(userEntity));
        clerkMetadataService.updatePublicMetadata(savedUser, organization.type(), organization.name());
        return savedUser;
    }

    private boolean hasPlaceholderOrganization(UserJpaEntity user) {
        return user.getOrganization() != null && "default".equals(user.getOrganization().getSlug());
    }

    private String nextAvailableSlug(String organizationName) {
        String baseSlug = slugify(organizationName);
        String slug = baseSlug;
        int suffix = 2;

        while (organizationRepository.findBySlug(slug).isPresent()) {
            slug = baseSlug + "-" + suffix++;
        }

        return slug;
    }

    private String slugify(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");

        return normalized.isBlank() ? "organization" : normalized;
    }
}
