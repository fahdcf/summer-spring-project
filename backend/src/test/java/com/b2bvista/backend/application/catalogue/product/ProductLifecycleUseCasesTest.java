package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductLifecycleUseCasesTest {

    private static final UUID ORGANIZATION_ID = UUID.randomUUID();
    private static final UUID PRODUCT_ID = UUID.randomUUID();

    @Mock
    private ProductRepositoryPort productRepositoryPort;

    private DeleteProductUseCase deleteProductUseCase;
    private ActivateProductUseCase activateProductUseCase;
    private DeactivateProductUseCase deactivateProductUseCase;

    @BeforeEach
    void setUp() {
        deleteProductUseCase = new DeleteProductUseCase(productRepositoryPort);
        activateProductUseCase = new ActivateProductUseCase(productRepositoryPort);
        deactivateProductUseCase = new DeactivateProductUseCase(productRepositoryPort);
        TenantContext.setTenantData(new TenantData(
                ORGANIZATION_ID, OrganizationType.SUPPLIER, UserRole.OWNER, PreferredLocale.EN
        ));
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void softDeleteMarksProductDeletedAndInactiveThroughTheTenantAwarePort() {
        when(productRepositoryPort.softDeleteById(PRODUCT_ID)).thenReturn(true);

        deleteProductUseCase.execute(PRODUCT_ID);

        verify(productRepositoryPort).softDeleteById(PRODUCT_ID);
    }

    @Test
    void activationRestoresProductWithoutChangingItsPublicationStatus() {
        when(productRepositoryPort.activateById(PRODUCT_ID)).thenReturn(true);

        activateProductUseCase.execute(PRODUCT_ID);

        verify(productRepositoryPort).activateById(PRODUCT_ID);
    }

    @Test
    void deactivationKeepsProductButMarksItInactive() {
        when(productRepositoryPort.deactivateById(PRODUCT_ID)).thenReturn(true);

        deactivateProductUseCase.execute(PRODUCT_ID);

        verify(productRepositoryPort).deactivateById(PRODUCT_ID);
    }

    @Test
    void missingOrCrossTenantProductIsReportedAsNotFound() {
        when(productRepositoryPort.softDeleteById(PRODUCT_ID)).thenReturn(false);
        when(productRepositoryPort.activateById(PRODUCT_ID)).thenReturn(false);

        assertThatThrownBy(() -> deleteProductUseCase.execute(PRODUCT_ID))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(error -> ((ResponseStatusException) error).getStatusCode().value())
                .isEqualTo(404);
        assertThatThrownBy(() -> activateProductUseCase.execute(PRODUCT_ID))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(error -> ((ResponseStatusException) error).getStatusCode().value())
                .isEqualTo(404);
    }
}
