package com.b2bvista.backend.commerce.api;

import com.b2bvista.backend.commerce.application.OrderService;
import com.b2bvista.backend.domain.model.enums.CommissionStatus;
import com.b2bvista.backend.domain.model.enums.OrderEventActorType;
import com.b2bvista.backend.domain.model.enums.OrderStatus;
import com.b2bvista.backend.infrastructure.security.RequireOrganizationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static com.b2bvista.backend.domain.model.enums.OrganizationType.ESTABLISHMENT;
import static com.b2bvista.backend.domain.model.enums.OrganizationType.SUPPLIER;

@RestController
@RequestMapping("/api/v1")
@Validated
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/establishment/orders")
    @RequireOrganizationType(ESTABLISHMENT)
    public OrdersPage buyerOrders(@RequestParam(defaultValue = "0") @PositiveOrZero int page) {
        return orderService.list(ESTABLISHMENT, page);
    }

    @GetMapping("/supplier/orders")
    @RequireOrganizationType(SUPPLIER)
    public OrdersPage supplierOrders(@RequestParam(defaultValue = "0") @PositiveOrZero int page) {
        return orderService.list(SUPPLIER, page);
    }

    @GetMapping("/establishment/orders/{id}")
    @RequireOrganizationType(ESTABLISHMENT)
    public OrderDetail buyerOrder(@PathVariable UUID id) {
        return orderService.detail(ESTABLISHMENT, id);
    }

    @GetMapping("/supplier/orders/{id}")
    @RequireOrganizationType(SUPPLIER)
    public OrderDetail supplierOrder(@PathVariable UUID id) {
        return orderService.detail(SUPPLIER, id);
    }

    @PostMapping("/establishment/orders/{id}/cancel")
    @RequireOrganizationType(ESTABLISHMENT)
    public OrderDetail cancel(@PathVariable UUID id) {
        return orderService.transition(ESTABLISHMENT, id, OrderStatus.CANCELLED);
    }

    @PatchMapping("/supplier/orders/{id}/status")
    @RequireOrganizationType(SUPPLIER)
    public OrderDetail fulfill(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        return orderService.transition(SUPPLIER, id, request.status());
    }

    public record OrdersPage(List<OrderSummary> content, int page, int totalPages) {}
    public record StatusRequest(@NotNull OrderStatus status) {}
    public record OrderSummary(
            UUID id, String number, String partnerName, OrderStatus status,
            BigDecimal subtotal, String currency, OffsetDateTime createdAt
    ) {}
    public record OrderDetail(
            OrderSummary order, BigDecimal commissionAmount, CommissionStatus commissionStatus,
            String deliveryAddress, String notes, List<Line> lines, List<Event> events
    ) {}
    public record Line(UUID id, String name, int quantity, BigDecimal unitPrice, BigDecimal total) {}
    public record Event(UUID id, String status, OrderEventActorType actor, OffsetDateTime createdAt) {}
}
