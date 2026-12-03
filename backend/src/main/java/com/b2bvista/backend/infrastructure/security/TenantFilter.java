package com.b2bvista.backend.infrastructure.security;

import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@Component("tenantFilter")
public class TenantFilter implements Filter {

    private final UserJpaRepository userJpaRepository;
    private final OrganizationJpaRepository organizationJpaRepository;

    public TenantFilter(UserJpaRepository userJpaRepository,
                        OrganizationJpaRepository organizationJpaRepository) {
        this.userJpaRepository = userJpaRepository;
        this.organizationJpaRepository = organizationJpaRepository;
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse,
                         FilterChain filterChain) throws IOException, ServletException {
        try {
            String path = ((HttpServletRequest) servletRequest).getRequestURI();
            if (path.startsWith("/api/")) {
                Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

                if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
                    tryResolveTenant(jwt);
                }
            }

            filterChain.doFilter(servletRequest, servletResponse);
        } finally {
            TenantContext.clear();
        }
    }

    private void tryResolveTenant(Jwt jwt) {
        String clerkUserId = jwt.getSubject();
        if (clerkUserId == null || clerkUserId.isEmpty()) {
            return;
        }

        Optional<UserJpaEntity> userOptional = userJpaRepository.findByClerkUserId(clerkUserId);
        if (userOptional.isEmpty()) {
            return;
        }

        UserJpaEntity user = userOptional.get();

        if (user.isDeleted() || user.getStatus() != UserStatus.ACTIVE) {
            return;
        }

        OrganizationJpaEntity organization = user.getOrganization();
        if (organization == null) {
            return;
        }

        if (organization.isDeleted() || organization.getStatus() != OrganizationStatus.ACTIVE) {
            return;
        }

        UUID organizationId = organization.getId();
        TenantContext.setTenantData(new TenantData(
                organizationId,
                organization.getType(),
                user.getRole(),
                resolvePreferredLocale(user.getPreferredLocale()),
                user.getId()
        ));
    }

    private PreferredLocale resolvePreferredLocale(String locale) {
        if (locale == null || locale.isBlank()) {
            return PreferredLocale.FR;
        }

        try {
            return PreferredLocale.fromCode(locale);
        }
        catch (IllegalArgumentException ignored) {
            return PreferredLocale.FR;
        }
    }
}
