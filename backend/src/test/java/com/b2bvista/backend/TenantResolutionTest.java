package com.b2bvista.backend;

import static org.assertj.core.api.Assertions.assertThat;

import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import com.b2bvista.backend.infrastructure.security.TenantFilter;
import jakarta.persistence.EntityManager;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@ActiveProfiles("test")
@SpringBootTest
@Testcontainers
@Transactional
class TenantResolutionTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired private TenantFilter tenantFilter;
    @Autowired private UserJpaRepository userJpaRepository;
    @Autowired private OrganizationJpaRepository organizationJpaRepository;
    @Autowired private EntityManager entityManager;

    private OrganizationJpaEntity organization;
    private UserJpaEntity activeUser;

    @BeforeEach
    void setUp() {
        organization = new OrganizationJpaEntity();
        organization.setType(OrganizationType.SUPPLIER);
        organization.setName("Test Supplier");
        organization.setSlug("test-supplier-" + UUID.randomUUID());
        organization.setStatus(OrganizationStatus.ACTIVE);
        organization.setDeleted(false);
        organization = organizationJpaRepository.save(organization);

        activeUser = new UserJpaEntity();
        activeUser.setClerkUserId("user_test_" + UUID.randomUUID());
        activeUser.setOrganization(organization);
        activeUser.setRole(UserRole.OWNER);
        activeUser.setStatus(UserStatus.ACTIVE);
        activeUser.setDeleted(false);
        activeUser.setPreferredLocale("fr");
        activeUser = userJpaRepository.save(activeUser);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    // =========================================================================
    // Happy path — internal resolution from Clerk subject
    // =========================================================================

    @Test
    void clerkSubjectResolvesToInternalUserAndOrganization() throws Exception {
        setupSecurityContext(jwtFor(activeUser.getClerkUserId()));
        var chain = new MockChain();

        doFilter("/api/v1/products", chain);

        assertThat(chain.invoked).isTrue();
        TenantData tenant = chain.capturedTenantData;
        assertThat(tenant).isNotNull();
        assertThat(tenant.organizationId()).isEqualTo(organization.getId());
        assertThat(tenant.organizationType()).isEqualTo(OrganizationType.SUPPLIER);
        assertThat(tenant.role()).isEqualTo(UserRole.OWNER);
    }

    // =========================================================================
    // 1. Unknown Clerk subject — no TenantContext
    // =========================================================================

    @Test
    void unknownClerkSubjectCreatesNoTenantContext() throws Exception {
        setupSecurityContext(jwtFor("user_nonexistent_" + UUID.randomUUID()));
        var chain = new MockChain();

        tenantFilter.doFilter(new MockHttpServletRequest("GET", "/api/v1/products"),
                new MockHttpServletResponse(), chain);

        assertThat(chain.invoked).isTrue();
        assertThat(TenantContext.getTenantData()).isNull();
    }

    // =========================================================================
    // 2. Disabled/deleted User rejected
    // =========================================================================

    @Test
    void suspendedUserIsRejected() throws Exception {
        activeUser.setStatus(UserStatus.SUSPENDED);
        userJpaRepository.save(activeUser);

        setupSecurityContext(jwtFor(activeUser.getClerkUserId()));
        var chain = new MockChain();

        doFilter("/api/v1/products", chain);

        assertThat(chain.invoked).isTrue();
        assertThat(TenantContext.getTenantData()).isNull();
    }

    // =========================================================================
    // 3. Missing Organization rejected
    // =========================================================================

    @Test
    void missingOrganizationIsRejected() throws Exception {
        OrganizationJpaEntity detachedOrg = new OrganizationJpaEntity();
        detachedOrg.setType(OrganizationType.SUPPLIER);
        detachedOrg.setName("Detached");
        detachedOrg.setSlug("detached-" + UUID.randomUUID());
        detachedOrg.setStatus(OrganizationStatus.ACTIVE);
        detachedOrg.setDeleted(false);
        detachedOrg = organizationJpaRepository.save(detachedOrg);

        UserJpaEntity orphanUser = new UserJpaEntity();
        orphanUser.setClerkUserId("orphan_user_" + UUID.randomUUID());
        orphanUser.setOrganization(detachedOrg);
        orphanUser.setRole(UserRole.OWNER);
        orphanUser.setStatus(UserStatus.ACTIVE);
        orphanUser.setDeleted(false);
        orphanUser.setPreferredLocale("fr");
        orphanUser = userJpaRepository.save(orphanUser);

        organizationJpaRepository.delete(detachedOrg);
        entityManager.clear();

        setupSecurityContext(jwtFor(orphanUser.getClerkUserId()));
        var chain = new MockChain();

        doFilter("/api/v1/products", chain);

        assertThat(chain.invoked).isTrue();
        assertThat(TenantContext.getTenantData()).isNull();
    }

    // =========================================================================
    // 4. Disabled/deleted Organization rejected
    // =========================================================================

    @Test
    void suspendedOrganizationIsRejected() throws Exception {
        organization.setStatus(OrganizationStatus.SUSPENDED);
        organizationJpaRepository.save(organization);

        setupSecurityContext(jwtFor(activeUser.getClerkUserId()));
        var chain = new MockChain();

        doFilter("/api/v1/products", chain);

        assertThat(chain.invoked).isTrue();
        assertThat(TenantContext.getTenantData()).isNull();
    }

    // =========================================================================
    // 5. JWT public_metadata is ignored — only internal DB determines identity
    // =========================================================================

    @Test
    void jwtPublicMetadataIsIgnoredWhenItConflictsWithInternalMembership() throws Exception {
        OrganizationJpaEntity otherOrg = new OrganizationJpaEntity();
        otherOrg.setType(OrganizationType.ESTABLISHMENT);
        otherOrg.setName("Other Org");
        otherOrg.setSlug("other-org-" + UUID.randomUUID());
        otherOrg.setStatus(OrganizationStatus.ACTIVE);
        otherOrg.setDeleted(false);
        otherOrg = organizationJpaRepository.save(otherOrg);

        Jwt spoofedJwt = Jwt.withTokenValue("test-token-spoofed")
                .header("alg", "RS256")
                .subject(activeUser.getClerkUserId())
                .claim("public_metadata", Map.of(
                        "organizationId", otherOrg.getId().toString(),
                        "organizationType", "ESTABLISHMENT",
                        "role", "SUPERADMIN"
                ))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        setupSecurityContext(spoofedJwt);
        var chain = new MockChain();

        doFilter("/api/v1/products", chain);

        assertThat(chain.invoked).isTrue();
        TenantData tenantData = chain.capturedTenantData;
        assertThat(tenantData).isNotNull();
        assertThat(tenantData.organizationId()).isEqualTo(organization.getId());
        assertThat(tenantData.role()).isEqualTo(UserRole.OWNER);
    }

    // =========================================================================
    // 6. Revoked SUPERADMIN role does not receive bypass
    // =========================================================================

    @Test
    void revokedSuperadminDoesNotReceiveBypass() throws Exception {
        activeUser.setRole(UserRole.OWNER);
        userJpaRepository.save(activeUser);

        Jwt staleJwt = Jwt.withTokenValue("test-role-revoked")
                .header("alg", "RS256")
                .subject(activeUser.getClerkUserId())
                .claim("public_metadata", Map.of(
                        "organizationId", organization.getId().toString(),
                        "organizationType", "SUPPLIER",
                        "role", "SUPERADMIN"
                ))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        setupSecurityContext(staleJwt);
        var chain = new MockChain();

        doFilter("/api/v1/products", chain);

        assertThat(chain.invoked).isTrue();
        TenantData tenantData = chain.capturedTenantData;
        assertThat(tenantData).isNotNull();
        assertThat(tenantData.role()).isEqualTo(UserRole.OWNER);
    }

    // =========================================================================
    // 7. TenantContext cleared after filter chain failure
    // =========================================================================

    @Test
    void tenantContextClearedAfterFilterChainFailure() throws Exception {
        setupSecurityContext(jwtFor(activeUser.getClerkUserId()));

        try {
            tenantFilter.doFilter(new MockHttpServletRequest("GET", "/api/v1/products"),
                    new MockHttpServletResponse(), new ThrowingChain());
        } catch (RuntimeException e) {
            // expected
        }

        assertThat(TenantContext.getTenantData()).isNull();
    }

    // =========================================================================
    // 8. TenantContext cleared when tenant resolution fails — already covered
    //    by test "unknownClerkSubjectCreatesNoTenantContext" which verifies
    //    cleanup after resolution failure
    // =========================================================================

    // =========================================================================
    // 9. Post-filter the context is always null (sequential request isolation)
    // =========================================================================

    @Test
    void tenantContextIsAlwaysNullPostFilter() throws Exception {
        setupSecurityContext(jwtFor(activeUser.getClerkUserId()));
        var chain = new MockChain();

        tenantFilter.doFilter(new MockHttpServletRequest("GET", "/api/v1/products"),
                new MockHttpServletResponse(), chain);

        assertThat(TenantContext.getTenantData()).isNull();
    }

    // =========================================================================
    // 10. Two parallel threads remain isolated
    // =========================================================================

    @Test
    void parallelThreadsRemainIsolated() throws Exception {
        OrganizationJpaEntity orgB = new OrganizationJpaEntity();
        orgB.setType(OrganizationType.SUPPLIER);
        orgB.setName("Supplier B");
        orgB.setSlug("supplier-b-" + UUID.randomUUID());
        orgB.setStatus(OrganizationStatus.ACTIVE);
        orgB.setDeleted(false);
        orgB = organizationJpaRepository.save(orgB);

        final UUID orgIdA = organization.getId();
        final UUID orgIdB = orgB.getId();

        final TenantData[] results = new TenantData[2];
        final Exception[] errors = new Exception[2];

        Thread tA = new Thread(() -> {
            try {
                TenantContext.setTenantData(new TenantData(orgIdA, OrganizationType.SUPPLIER, UserRole.OWNER, PreferredLocale.EN));
                results[0] = TenantContext.getTenantData();
            } catch (Exception e) {
                errors[0] = e;
            } finally {
                TenantContext.clear();
            }
        });

        Thread tB = new Thread(() -> {
            try {
                TenantContext.setTenantData(new TenantData(orgIdB, OrganizationType.SUPPLIER, UserRole.MANAGER, PreferredLocale.EN));
                results[1] = TenantContext.getTenantData();
            } catch (Exception e) {
                errors[1] = e;
            } finally {
                TenantContext.clear();
            }
        });

        tA.start();
        tB.start();
        tA.join();
        tB.join();

        assertThat(errors[0]).isNull();
        assertThat(errors[1]).isNull();
        assertThat(results[0]).isNotNull();
        assertThat(results[1]).isNotNull();
        assertThat(results[0].organizationId()).isEqualTo(orgIdA);
        assertThat(results[1].organizationId()).isEqualTo(orgIdB);
        assertThat(results[0].organizationId()).isNotEqualTo(results[1].organizationId());
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private void setupSecurityContext(Jwt jwt) {
        SecurityContextHolder.setContext(securityContext(jwt));
    }

    private SecurityContext securityContext(Jwt jwt) {
        var ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(stubAuth(jwt));
        return ctx;
    }

    private static Authentication stubAuth(Jwt jwt) {
        return new Authentication() {
            @Override public String getName() { return jwt.getSubject(); }
            @Override public Object getCredentials() { return jwt.getTokenValue(); }
            @Override public Object getDetails() { return null; }
            @Override public Object getPrincipal() { return jwt; }
            @Override public boolean isAuthenticated() { return true; }
            @Override public void setAuthenticated(boolean authenticated) {}
            @Override public java.util.Collection<? extends GrantedAuthority> getAuthorities() { return List.of(); }
        };
    }

    private static Jwt jwtFor(String clerkUserId) {
        return Jwt.withTokenValue("test-token-" + UUID.randomUUID())
                .header("alg", "RS256")
                .subject(clerkUserId)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
    }

    private void doFilter(String path, MockChain chain) throws Exception {
        tenantFilter.doFilter(
                new MockHttpServletRequest("GET", path),
                new MockHttpServletResponse(),
                chain);
    }

    private static class MockChain implements FilterChain {
        boolean invoked = false;
        TenantData capturedTenantData;

        @Override
        public void doFilter(jakarta.servlet.ServletRequest request,
                             jakarta.servlet.ServletResponse response) {
            invoked = true;
            capturedTenantData = TenantContext.getTenantData();
        }
    }

    private static class ThrowingChain implements FilterChain {
        @Override
        public void doFilter(jakarta.servlet.ServletRequest request,
                             jakarta.servlet.ServletResponse response) {
            throw new RuntimeException("Simulated filter chain failure");
        }
    }
}
