package com.b2bvista.backend.commerce;

import com.b2bvista.backend.commerce.api.CartItemRequest;
import com.b2bvista.backend.commerce.api.CartResponse;
import com.b2bvista.backend.commerce.api.UpdateCartItemRequest;
import com.b2bvista.backend.commerce.application.CartService;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.persistence.commerce.CartEntity;
import com.b2bvista.backend.infrastructure.persistence.commerce.CartItemEntity;
import com.b2bvista.backend.infrastructure.persistence.commerce.CartItemRepository;
import com.b2bvista.backend.infrastructure.persistence.commerce.CartRepository;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductLocalizationRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductRepository;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CartServiceTest {

    private final CartRepository cartRepository = mock(CartRepository.class);
    private final CartItemRepository cartItemRepository = mock(CartItemRepository.class);
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductLocalizationRepository localizationRepository = mock(ProductLocalizationRepository.class);
    private final CartService service = new CartService(cartRepository, cartItemRepository, productRepository, localizationRepository);

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void addingAnItemCreatesCartAndGroupsItBySupplier() {
        UUID userId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        ProductEntity product = product(UUID.randomUUID(), UUID.randomUUID(), "Olive oil", "MAD", "12.50");
        CartEntity cart = new CartEntity();
        cart.setId(UUID.randomUUID());

        TenantContext.setTenantData(new TenantData(organizationId, OrganizationType.ESTABLISHMENT, UserRole.OWNER, PreferredLocale.FR, userId));
        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));
        when(localizationRepository.findByProductId(product.getId())).thenReturn(java.util.List.of());
        when(cartRepository.findForUpdate(organizationId, userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId())).thenReturn(Optional.empty());

        CartResponse response = service.addItem(new CartItemRequest(product.getId(), 2));

        assertThat(response.suppliers()).hasSize(1);
        assertThat(response.suppliers().get(0).lines()).singleElement().extracting(CartResponse.CartLine::quantity).isEqualTo(2);
        assertThat(response.totalAmount()).isEqualByComparingTo("25.00");
    }

    @Test
    void unavailableProductIsRejectedWith422() {
        UUID userId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        ProductEntity product = product(UUID.randomUUID(), UUID.randomUUID(), "Draft item", "MAD", "10.00");
        product.setPublicationStatus(PublicationStatus.DRAFT);

        TenantContext.setTenantData(new TenantData(organizationId, OrganizationType.ESTABLISHMENT, UserRole.STAFF, PreferredLocale.FR, userId));
        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> service.addItem(new CartItemRequest(product.getId(), 1)))
                .hasMessageContaining("422 UNPROCESSABLE_ENTITY");
    }

    @Test
    void cartItemOutsideCurrentTenantIsRejectedWith422() {
        UUID userId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();

        TenantContext.setTenantData(new TenantData(organizationId, OrganizationType.ESTABLISHMENT, UserRole.MANAGER, PreferredLocale.FR, userId));
        when(cartItemRepository.findOwnedItem(itemId, organizationId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateItem(itemId, new UpdateCartItemRequest(2)))
                .hasMessageContaining("422 UNPROCESSABLE_ENTITY");
    }

    private ProductEntity product(UUID productId, UUID supplierId, String name, String currency, String price) {
        OrganizationJpaEntity supplier = new OrganizationJpaEntity();
        supplier.setId(supplierId);
        supplier.setName("Supplier");
        supplier.setStatus(com.b2bvista.backend.domain.model.enums.OrganizationStatus.ACTIVE);
        supplier.setType(OrganizationType.SUPPLIER);
        ProductEntity product = new ProductEntity();
        product.setId(productId);
        product.setOrganization(supplier);
        product.setName(name);
        product.setBasePrice(new BigDecimal(price));
        product.setCurrency(currency);
        product.setActive(true);
        product.setDeleted(false);
        product.setPublicationStatus(PublicationStatus.PUBLISHED);
        return product;
    }
}
