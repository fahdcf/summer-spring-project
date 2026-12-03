package com.b2bvista.backend.me.api;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath; // For Spring Boot 3.4+
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.b2bvista.backend.infrastructure.clerk.ClerkMetadataService;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;

@SpringBootTest(properties = {
        "spring.main.allow-bean-definition-overriding=true",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({MeAuthIntegrationTests.TestAuthConfig.class, MeAuthIntegrationTests.MockDbConfig.class})
class MeAuthIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    // --- Using MockitoBean directly prevents AOP dynamic proxy wrapping ---
    @MockitoBean 
    private UserJpaRepository userRepository;

    @MockitoBean
    private OrganizationJpaRepository organizationRepository;

    @MockitoBean
    private ClerkMetadataService clerkMetadataService;

    @BeforeEach
    void setUp() {
        reset(userRepository);
    }

    @Test
    void requestWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validJwtAndExistingUserReturnsProfile() throws Exception {
        OrganizationJpaEntity organization = new OrganizationJpaEntity();
        organization.setId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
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

        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", "Bearer valid-token")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.organizationId").value("11111111-1111-1111-1111-111111111111"))
                .andExpect(jsonPath("$.organizationType").value("SUPPLIER"))
                .andExpect(jsonPath("$.organizationName").value("Acme Supplies"))
                .andExpect(jsonPath("$.preferredLocale").value("en"));
    }

    @Test
    void validLocaleUpdateIsPersistedAndReturned() throws Exception {
        UserJpaEntity user = new UserJpaEntity();
        user.setClerkUserId("user_123");
        user.setPreferredLocale("fr");

        when(userRepository.findByClerkUserId("user_123")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(patch("/api/v1/me/locale")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"locale\":\"ar\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredLocale").value("ar"));
    }

    @Test
    void unsupportedLocaleIsRejected() throws Exception {
        mockMvc.perform(patch("/api/v1/me/locale")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"locale\":\"de\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void validJwtWithoutUserReturnsOnboardingRequired() throws Exception {
        when(userRepository.findByClerkUserId("user_123")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", "Bearer valid-token")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ONBOARDING_REQUIRED"))
                .andExpect(jsonPath("$.message").value("Onboarding required"));
    }

    // --- The Magic: Feeding Spring Boot a Fake Database ---
    @TestConfiguration
    static class MockDbConfig {
        @Bean
        @Primary
        public DataSource dataSource() throws java.sql.SQLException {
            DataSource dataSource = Mockito.mock(DataSource.class, Mockito.RETURNS_DEEP_STUBS);
            
            // Break Hibernate's infinite warning loop caused by deep stubs returning non-null mock warnings
            Mockito.when(dataSource.getConnection().getWarnings()).thenReturn(null);
            Mockito.when(dataSource.getConnection(Mockito.anyString(), Mockito.anyString()).getWarnings()).thenReturn(null);
            
            return dataSource;
        }
    }

    @TestConfiguration
    static class TestAuthConfig {

        // Note: The Repository and Service mock beans have been cleanly moved to @MockitoBean annotations 
        // on the class fields to avoid Spring dynamic proxy interception issues.

        @Bean
        @Primary
        JwtDecoder jwtDecoder() {
            return token -> {
                if (!"valid-token".equals(token)) {
                    throw new JwtException("Invalid token");
                }

                return Jwt.withTokenValue(token)
                        .header("alg", "none")
                        .subject("user_123")
                        .claim("sub", "user_123")
                        .claim("iss", "https://clerk.test")
                        .issuedAt(Instant.parse("2026-07-15T00:00:00Z"))
                        .expiresAt(Instant.parse("2026-07-15T01:00:00Z"))
                        .build();
            };
        }
    }
}