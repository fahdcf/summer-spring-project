package com.b2bvista.backend.establishment.application;

import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.establishment.api.OrganizationResponse;
import com.b2bvista.backend.establishment.api.UpdateAddressRequest;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumSet;

@Service
public class EstablishmentOrganizationService {

    private static final EnumSet<UserRole> ADDRESS_WRITE_ROLES = EnumSet.of(UserRole.OWNER, UserRole.MANAGER);
    private final OrganizationJpaRepository organizationRepository;

    public EstablishmentOrganizationService(OrganizationJpaRepository organizationRepository) {
        this.organizationRepository = organizationRepository;
    }

    @Transactional(readOnly = true)
    public OrganizationResponse getOrganization() {
        OrganizationJpaEntity organization = currentOrganization();
        return toResponse(organization);
    }

    @Transactional
    public OrganizationResponse updateAddress(UpdateAddressRequest request) {
        TenantData tenant = currentTenant();
        if (!ADDRESS_WRITE_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "OWNER or MANAGER role required");
        }
        OrganizationJpaEntity organization = currentOrganization();
        organization.setAddress(request.address().trim());
        return toResponse(organizationRepository.save(organization));
    }

    private OrganizationJpaEntity currentOrganization() {
        TenantData tenant = currentTenant();
        return organizationRepository.findById(tenant.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
    }

    private TenantData currentTenant() {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null || tenant.organizationId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tenant context is required");
        }
        return tenant;
    }

    private OrganizationResponse toResponse(OrganizationJpaEntity organization) {
        return new OrganizationResponse(organization.getId(), organization.getName(), organization.getPhone(), organization.getAddress());
    }
}
