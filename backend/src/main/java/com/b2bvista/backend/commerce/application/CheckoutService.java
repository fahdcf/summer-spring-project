package com.b2bvista.backend.commerce.application;

import com.b2bvista.backend.commerce.api.CheckoutController;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.OrderEventActorType;
import com.b2bvista.backend.domain.model.enums.OrderStatus;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.infrastructure.persistence.commerce.*;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CheckoutService {
    private final CartRepository carts;
    private final ProductRepository products;
    private final UserJpaRepository users;
    private final OrderGroupRepository groups;
    private final OrderRepository orders;
    private final ProductSnapshotRepository productSnapshots;
    private final UserSnapshotRepository userSnapshots;
    private final PlatformCommissionService commission;

    public CheckoutService(
            CartRepository carts, ProductRepository products, UserJpaRepository users,
            OrderGroupRepository groups, OrderRepository orders, ProductSnapshotRepository productSnapshots,
            UserSnapshotRepository userSnapshots, PlatformCommissionService commission
    ) {
        this.carts = carts;
        this.products = products;
        this.users = users;
        this.groups = groups;
        this.orders = orders;
        this.productSnapshots = productSnapshots;
        this.userSnapshots = userSnapshots;
        this.commission = commission;
    }

    @Transactional
    public Result checkout(UUID key, CheckoutController.Request request) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null || tenant.userId() == null || tenant.organizationId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tenant context is required");
        }
        if (tenant.organizationType() != OrganizationType.ESTABLISHMENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Establishment organization required");
        }

        CartEntity cart = carts.findForUpdate(tenant.organizationId(), tenant.userId())
                .orElseThrow(() -> invalid("CART_EMPTY"));
        OrderGroupEntity existing = groups.findByBuyerOrganizationIdAndBuyerUserIdAndCheckoutKey(
                tenant.organizationId(), tenant.userId(), key).orElse(null);
        if (existing != null) {
            return new Result(receipt(existing, orders.findByOrderGroupIdOrderByOrderNumber(existing.getId())), true);
        }
        if (cart.getItems().isEmpty()) {
            throw invalid("CART_EMPTY");
        }
        if (request != null && request.cartUpdatedAt() != null
                && !request.cartUpdatedAt().toInstant().equals(cart.getUpdatedAt().toInstant())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "CART_CHANGED");
        }

        var buyer = users.findById(tenant.userId()).orElseThrow();
        OrganizationJpaEntity establishment = buyer.getOrganization();
        String address = establishment.getAddress();
        if (address == null || address.isBlank()) {
            throw invalid("ADDRESS_REQUIRED");
        }

        Map<UUID, List<OrderLineEntity>> linesBySupplier = new LinkedHashMap<>();
        String currency = cart.getItems().iterator().next().getCurrency();
        for (CartItemEntity item : cart.getItems()) {
            ProductEntity product = products.findById(item.getProductId())
                    .orElseThrow(() -> invalid("PRODUCT_UNAVAILABLE"));
            var supplier = product.getOrganization();
            if (product.isDeleted() || !product.isActive() || product.getPublicationStatus() != PublicationStatus.PUBLISHED
                    || supplier.isDeleted() || supplier.getStatus() != OrganizationStatus.ACTIVE
                    || supplier.getType() != OrganizationType.SUPPLIER) {
                throw invalid("PRODUCT_UNAVAILABLE");
            }
            if (!currency.equals(item.getCurrency()) || !currency.equals(product.getCurrency())) {
                throw invalid("CURRENCY_MISMATCH");
            }
            ProductSnapshotEntity snapshot = new ProductSnapshotEntity();
            snapshot.setSourceProductId(product.getId());
            snapshot.setOrganizationId(supplier.getId());
            snapshot.setName(product.getName());
            snapshot.setSlug(product.getSlug());
            snapshot.setSku(product.getSku());
            snapshot.setBasePrice(product.getBasePrice());
            snapshot.setCurrency(currency);
            snapshot.setUnit(product.getUnit());
            snapshot.setPublicationStatus(product.getPublicationStatus());
            snapshot.setImageUrl(product.getImageUrl());

            OrderLineEntity line = new OrderLineEntity();
            line.setProductSnapshot(snapshot);
            line.setQuantity(item.getQuantity());
            line.setUnitPrice(item.getUnitPrice());
            line.setLineTotal(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            line.setCurrency(currency);
            linesBySupplier.computeIfAbsent(supplier.getId(), ignored -> new ArrayList<>()).add(line);
        }

        BigDecimal rate = commission.currentRate();
        var actor = userSnapshots.save(UserSnapshotEntity.fromUser(buyer));
        var group = new OrderGroupEntity();
        group.setBuyerOrganizationId(tenant.organizationId());
        group.setBuyerUserId(tenant.userId());
        group.setCurrency(currency);
        group.setCheckoutKey(key);
        group.setPlacedAt(OffsetDateTime.now());
        groups.save(group);

        List<OrderEntity> placed = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (var entry : linesBySupplier.entrySet()) {
            var order = new OrderEntity();
            order.setOrderGroup(group);

            order.setSupplierOrganizationId(entry.getKey());
            order.setDeliveryAddress(address);
            order.setNotes(request == null || request.notes() == null || request.notes().isBlank()
                    ? null : request.notes().trim());
            order.setCurrency(currency);
            order.setCommissionRate(rate);

            BigDecimal subtotal = BigDecimal.ZERO;
            for (OrderLineEntity line : entry.getValue()) {
                productSnapshots.save(line.getProductSnapshot());
                line.setOrder(order);
                order.getLines().add(line);
                subtotal = subtotal.add(line.getLineTotal());
            }
            BigDecimal amount = subtotal.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            if (subtotal.precision() > 14 || amount.precision() > 12) {
                throw invalid("ORDER_TOTAL_TOO_LARGE");
            }
            order.setSubtotal(subtotal);
            order.setCommissionAmount(amount);
            order.recordEvent(OrderStatus.PENDING, OrderEventActorType.BUYER, actor);
            orders.save(order);
            placed.add(order);
            total = total.add(subtotal);
        }

        if (total.precision() > 14) {
            throw invalid("ORDER_TOTAL_TOO_LARGE");
        }
        group.setTotalAmount(total);
        cart.getItems().clear();
        cart.setUpdatedAt(OffsetDateTime.now());
        return new Result(receipt(group, placed), false);
    }

    private CheckoutController.Receipt receipt(OrderGroupEntity group, List<OrderEntity> placed) {
        var summaries = placed.stream()
                .sorted(java.util.Comparator.comparing(OrderEntity::getOrderNumber))
                .map(order -> new CheckoutController.PlacedOrder(
                        order.getId(), order.getOrderNumber(), order.getSupplierOrganizationId(), order.getSubtotal()))
                .toList();
        return new CheckoutController.Receipt(group.getId(), group.getTotalAmount(), group.getCurrency(), summaries);
    }

    private ResponseStatusException invalid(String code) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, code);
    }

    public record Result(CheckoutController.Receipt receipt, boolean replayed) {}
}
