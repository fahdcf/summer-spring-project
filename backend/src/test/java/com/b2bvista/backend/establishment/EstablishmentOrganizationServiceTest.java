package com.b2bvista.backend.establishment;

import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.establishment.api.OrganizationResponse;
import com.b2bvista.backend.establishment.api.UpdateAddressRequest;
import com.b2bvista.backend.establishment.application.EstablishmentOrganizationService;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EstablishmentOrganizationServiceTest {

    private final OrganizationJpaRepository repository = mock(OrganizationJpaRepository.class);
    private final EstablishmentOrganizationService service = new EstablishmentOrganizationService(repository);

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void ownerCanUpdateAddressAndWhitespaceIsTrimmed() {
        UUID organizationId = UUID.randomUUID();
        OrganizationJpaEntity organization = organization(organizationId);
        TenantContext.setTenantData(new TenantData(organizationId, OrganizationType.ESTABLISHMENT, UserRole.OWNER, PreferredLocale.FR, UUID.randomUUID()));
        when(repository.findById(organizationId)).thenReturn(Optional.of(organization));
        when(repository.save(any(OrganizationJpaEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrganizationResponse response = service.updateAddress(new UpdateAddressRequest("  12 Main Street  "));

        assertThat(response.address()).isEqualTo("12 Main Street");
        assertThat(organization.getAddress()).isEqualTo("12 Main Street");
    }

    @Test
    void staffCannotUpdateAddress() {
        UUID organizationId = UUID.randomUUID();
        TenantContext.setTenantData(new TenantData(organizationId, OrganizationType.ESTABLISHMENT, UserRole.STAFF, PreferredLocale.FR, UUID.randomUUID()));

        assertThatThrownBy(() -> service.updateAddress(new UpdateAddressRequest("12 Main Street")))
                .hasMessageContaining("403 FORBIDDEN");
    }

    private OrganizationJpaEntity organization(UUID id) {
        OrganizationJpaEntity organization = new OrganizationJpaEntity();
        organization.setId(id);
        organization.setName("Restaurant");
        organization.setPhone("+212600000000");
        return organization;
    }
}
