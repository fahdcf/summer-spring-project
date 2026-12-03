package com.b2bvista.backend.commerce.application;

import com.b2bvista.backend.commerce.api.CartResponse;
import com.b2bvista.backend.commerce.api.CartItemRequest;
import com.b2bvista.backend.commerce.api.UpdateCartItemRequest;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.persistence.commerce.CartEntity;
import com.b2bvista.backend.infrastructure.persistence.commerce.CartItemEntity;
import com.b2bvista.backend.infrastructure.persistence.commerce.CartItemRepository;
import com.b2bvista.backend.infrastructure.persistence.commerce.CartRepository;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductLocalizationEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductLocalizationRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductRepository;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CartService {

    private static final java.util.EnumSet<UserRole> WRITE_ROLES =
            java.util.EnumSet.of(UserRole.OWNER, UserRole.MANAGER, UserRole.STAFF);

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final ProductLocalizationRepository localizationRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            ProductLocalizationRepository localizationRepository
    ) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.localizationRepository = localizationRepository;
    }

    @Transactional(readOnly = true)
    public CartResponse getCart() {
        TenantData tenant = tenant(false);
        return cartRepository.findByOrganizationIdAndOwnerUserId(tenant.organizationId(), tenant.userId())
                .map(this::toResponse)
                .orElseGet(() -> emptyResponse());
    }

    @Transactional
    public CartResponse addItem(CartItemRequest request) {
        TenantData tenant = tenant(true);
        ProductEntity product = availableProduct(request.productId());
        cartRepository.createIfAbsent(tenant.organizationId(), tenant.userId());
        CartEntity cart = cartRepository.findForUpdate(tenant.organizationId(), tenant.userId()).orElseThrow();
        for (CartItemEntity existing : cart.getItems()) {
            if (!existing.getCurrency().equals(product.getCurrency())) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "CURRENCY_MISMATCH");
            }
        }

        CartItemEntity item = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId())
                .orElseGet(() -> {
                    CartItemEntity created = new CartItemEntity();
                    created.setCart(cart);
                    created.setProductId(product.getId());
                    created.setQuantity(0);
                    created.setUnitPrice(product.getBasePrice());
                    created.setCurrency(product.getCurrency());
                    cart.getItems().add(created);
                    return created;
        });
        int quantity = item.getQuantity() + request.normalizedQuantity();
        if (quantity > 10_000) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "CART_QUANTITY_LIMIT");
        }
        item.setQuantity(quantity);
        cartItemRepository.save(item);
        cart.setUpdatedAt(OffsetDateTime.now());
        cartRepository.save(cart);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse updateItem(UUID itemId, UpdateCartItemRequest request) {
        TenantData tenant = tenant(true);
        cartRepository.findForUpdate(tenant.organizationId(), tenant.userId()).orElseThrow(this::unavailableCartItem);
        CartItemEntity item = cartItemRepository.findOwnedItem(itemId, tenant.organizationId(), tenant.userId())
                .orElseThrow(this::unavailableCartItem);
        item.setQuantity(request.quantity());
        item.getCart().setUpdatedAt(OffsetDateTime.now());
        cartItemRepository.save(item);
        return toResponse(item.getCart());
    }

    @Transactional
    public CartResponse removeItem(UUID itemId) {
        TenantData tenant = tenant(true);
        cartRepository.findForUpdate(tenant.organizationId(), tenant.userId()).orElseThrow(this::unavailableCartItem);
        CartItemEntity item = cartItemRepository.findOwnedItem(itemId, tenant.organizationId(), tenant.userId())
                .orElseThrow(this::unavailableCartItem);
        CartEntity cart = item.getCart();
        cart.getItems().remove(item);
        cartItemRepository.delete(item);
        cart.setUpdatedAt(OffsetDateTime.now());
        return toResponse(cart);
    }


    private ProductEntity availableProduct(UUID productId) {
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> unavailableProduct());
        if (product.isDeleted()
                || !product.isActive()
                || product.getOrganization().isDeleted()
                || product.getOrganization().getStatus() != OrganizationStatus.ACTIVE
                || product.getOrganization().getType() != OrganizationType.SUPPLIER
                || product.getPublicationStatus() != com.b2bvista.backend.domain.model.enums.PublicationStatus.PUBLISHED) {
            throw unavailableProduct();
        }
        if (product.getBasePrice() == null || product.getCurrency() == null) {
            throw unavailableProduct();
        }
        return product;
    }

    private CartResponse toResponse(CartEntity cart) {
        Map<UUID, SupplierAccumulator> groups = new LinkedHashMap<>();
        List<CartItemEntity> items = new ArrayList<>(cart.getItems());
        items.sort(Comparator.comparing(CartItemEntity::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        for (CartItemEntity item : items) {
            ProductEntity product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> unavailableProduct());
            UUID supplierId = product.getOrganization().getId();
            SupplierAccumulator group = groups.computeIfAbsent(supplierId,
                    ignored -> new SupplierAccumulator(supplierId, product.getOrganization().getName(), item.getCurrency()));
            BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            group.lines.add(new CartResponse.CartLine(
                    item.getId(), product.getId(), localizedTitle(product), product.getImageUrl(),
                    item.getUnitPrice(), item.getCurrency(), product.getUnit(), item.getQuantity(), lineTotal
            ));
            group.subtotal = group.subtotal.add(lineTotal);
            group.totalItems += item.getQuantity();
        }

        List<CartResponse.SupplierCartGroup> suppliers = groups.values().stream()
                .map(group -> new CartResponse.SupplierCartGroup(
                        group.supplierId, group.supplierName, List.copyOf(group.lines), group.subtotal, group.currency))
                .toList();
        BigDecimal total = suppliers.stream().map(CartResponse.SupplierCartGroup::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        String currency = suppliers.isEmpty() ? "MAD" : suppliers.get(0).currency();
        int totalItems = groups.values().stream().mapToInt(group -> group.totalItems).sum();
        return new CartResponse(cart.getId(), suppliers, total, currency, totalItems, cart.getUpdatedAt());
    }

    private String localizedTitle(ProductEntity product) {
        TenantData tenant = TenantContext.getTenantData();
        String preferred = tenant == null ? "fr" : tenant.preferredLocaleOrDefault().code();
        List<ProductLocalizationEntity> localizations = localizationRepository.findByProductId(product.getId());
        return localizations.stream().filter(item -> preferred.equals(item.getLanguage())).map(ProductLocalizationEntity::getName)
                .findFirst()
                .orElseGet(() -> localizations.stream().filter(item -> "fr".equals(item.getLanguage())).map(ProductLocalizationEntity::getName)
                        .findFirst().orElse(product.getName()));
    }

    private CartResponse emptyResponse() {
        return new CartResponse(null, List.of(), BigDecimal.ZERO, "MAD", 0, null);
    }

    private TenantData tenant(boolean write) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null || tenant.organizationId() == null || tenant.userId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tenant context is required");
        }
        if (tenant.organizationType() != OrganizationType.ESTABLISHMENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Establishment organization required");
        }
        if (write && !WRITE_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "OWNER, MANAGER or STAFF role required");
        }
        return tenant;
    }

    private ResponseStatusException unavailableProduct() {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Product is unavailable");
    }

    private ResponseStatusException unavailableCartItem() {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Cart item is unavailable");
    }

    private static final class SupplierAccumulator {
        private final UUID supplierId;
        private final String supplierName;
        private final String currency;
        private final List<CartResponse.CartLine> lines = new ArrayList<>();
        private BigDecimal subtotal = BigDecimal.ZERO;
        private int totalItems;

        private SupplierAccumulator(UUID supplierId, String supplierName, String currency) {
            this.supplierId = supplierId;
            this.supplierName = supplierName;
            this.currency = currency;
        }
    }
}
