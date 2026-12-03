package com.b2bvista.backend.commerce.application;

import com.b2bvista.backend.commerce.api.OrderController.*;
import com.b2bvista.backend.domain.model.enums.CommissionStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.OrderEventActorType;
import com.b2bvista.backend.domain.model.enums.OrderStatus;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.persistence.commerce.OrderEntity;
import com.b2bvista.backend.infrastructure.persistence.commerce.OrderEventLogEntity;
import com.b2bvista.backend.infrastructure.persistence.commerce.OrderLineEntity;
import com.b2bvista.backend.infrastructure.persistence.commerce.OrderRepository;
import com.b2bvista.backend.infrastructure.persistence.commerce.UserSnapshotEntity;
import com.b2bvista.backend.infrastructure.persistence.commerce.UserSnapshotRepository;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final OrganizationJpaRepository organizations;
    private final UserJpaRepository users;
    private final UserSnapshotRepository userSnapshots;

    public OrderService(OrderRepository orders, OrganizationJpaRepository organizations,
                        UserJpaRepository users, UserSnapshotRepository userSnapshots) {
        this.orders = orders;
        this.organizations = organizations;
        this.users = users;
        this.userSnapshots = userSnapshots;
    }

    @Transactional(readOnly = true)
    public OrdersPage list(OrganizationType type, int page) {
        TenantData tenant = tenantFor(type);
        var paging = PageRequest.of(page, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var results = type == OrganizationType.ESTABLISHMENT
                ? orders.findByOrderGroupBuyerOrganizationId(tenant.organizationId(), paging)
                : orders.findBySupplierOrganizationId(tenant.organizationId(), paging);
        var partnerIds = results.map(order -> partnerId(order, type)).getContent();
        Map<UUID, String> names = new HashMap<>();
        for (var organization : organizations.findAllById(partnerIds)) {
            names.put(organization.getId(), organization.getName());
        }
        List<OrderSummary> content = results.map(order -> summary(order, names.get(partnerId(order, type)))).getContent();
        return new OrdersPage(content, page, results.getTotalPages());
    }

    @Transactional(readOnly = true)
    public OrderDetail detail(OrganizationType type, UUID id) {
        UUID organizationId = tenantFor(type).organizationId();
        var order = (type == OrganizationType.ESTABLISHMENT
                ? orders.findByIdAndOrderGroupBuyerOrganizationId(id, organizationId)
                : orders.findByIdAndSupplierOrganizationId(id, organizationId))
                .orElseThrow(this::notFound);
        return detail(order, type);
    }

    @Transactional
    public OrderDetail transition(OrganizationType type, UUID id, OrderStatus next) {
        TenantData tenant = tenantFor(type);
        if (tenant.role() != UserRole.OWNER && tenant.role() != UserRole.MANAGER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "An owner or manager is required");
        }

        boolean buyer = type == OrganizationType.ESTABLISHMENT;
        var order = (buyer ? orders.lockForBuyer(id, tenant.organizationId())
                : orders.lockForSupplier(id, tenant.organizationId())).orElseThrow(this::notFound);
        OrderStatus current = order.getStatus();
        if (!buyer && current == next) {
            return detail(order, type);
        }
        boolean allowed = buyer ? current == OrderStatus.PENDING && next == OrderStatus.CANCELLED
                : switch (current) {
                    case PENDING -> next == OrderStatus.CONFIRMED || next == OrderStatus.CANCELLED;
                    case CONFIRMED -> next == OrderStatus.IN_PREPARATION;
                    case IN_PREPARATION -> next == OrderStatus.SHIPPED;
                    case SHIPPED -> next == OrderStatus.DELIVERED;
                    default -> false;
                };
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "ORDER_TRANSITION_NOT_ALLOWED");
        }

        var actor = userSnapshots.save(UserSnapshotEntity.fromUser(users.findById(tenant.userId()).orElseThrow()));
        order.setStatus(next);
        if (next == OrderStatus.DELIVERED) {
            order.setCommissionStatus(CommissionStatus.EARNED);
        } else if (next == OrderStatus.CANCELLED) {
            order.setCommissionStatus(CommissionStatus.CANCELLED);
        }
        order.recordEvent(next, buyer ? OrderEventActorType.BUYER : OrderEventActorType.SUPPLIER, actor);
        orders.flush();
        return detail(order, type);
    }

    private TenantData tenantFor(OrganizationType type) {
        var tenant = TenantContext.getTenantData();
        if (tenant == null || tenant.userId() == null || tenant.organizationId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tenant context is required");
        }
        if (tenant.organizationType() != type) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization type does not match this order portal");
        }
        return tenant;
    }

    private OrderDetail detail(OrderEntity order, OrganizationType type) {
        String partnerName = organizations.findById(partnerId(order, type))
                .map(OrganizationJpaEntity::getName).orElse(null);
        List<Line> lines = order.getLines().stream()
                .sorted(Comparator.comparing(OrderLineEntity::getCreatedAt).thenComparing(OrderLineEntity::getId))
                .map(line -> new Line(line.getId(), line.getProductSnapshot().getName(),
                        line.getQuantity(), line.getUnitPrice(), line.getLineTotal()))
                .toList();
        List<Event> events = order.getEventLogs().stream()
                .sorted(Comparator.comparing(OrderEventLogEntity::getCreatedAt).thenComparing(OrderEventLogEntity::getId))
                .map(event -> new Event(event.getId(), event.getEventType(), event.getActorType(), event.getCreatedAt()))
                .toList();
        return new OrderDetail(summary(order, partnerName), order.getCommissionAmount(), order.getCommissionStatus(),
                order.getDeliveryAddress(), order.getNotes(), lines, events);
    }

    private UUID partnerId(OrderEntity order, OrganizationType type) {
        return type == OrganizationType.ESTABLISHMENT
                ? order.getSupplierOrganizationId() : order.getOrderGroup().getBuyerOrganizationId();
    }

    private OrderSummary summary(OrderEntity order, String partnerName) {
        return new OrderSummary(order.getId(), order.getOrderNumber(), partnerName, order.getStatus(),
                order.getSubtotal(), order.getCurrency(), order.getCreatedAt());
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND");
    }
}
