package com.b2bvista.backend.infrastructure.persistence.commerce;

import com.b2bvista.backend.domain.model.enums.CommissionStatus;
import com.b2bvista.backend.domain.model.enums.OrderStatus;
import com.b2bvista.backend.domain.model.enums.OrderEventActorType;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * JPA entity for a single-supplier order (table {@code orders}), a child of an
 * {@link OrderGroupEntity}. Traceable entities referencing it are restricted
 * from deletion (ON DELETE RESTRICT).
 */
@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_orders_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
public class OrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_group_id", nullable = false)
    private OrderGroupEntity orderGroup;

    @Column(name = "supplier_organization_id", nullable = false)
    private UUID supplierOrganizationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "commission_status", nullable = false, length = 20)
    private CommissionStatus commissionStatus = CommissionStatus.PENDING;

    @Column(name = "order_number", nullable = false, length = 44)
    private String orderNumber;

    @Column(name = "delivery_address", columnDefinition = "TEXT")
    private String deliveryAddress;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "commission_rate", precision = 7, scale = 6)
    private BigDecimal commissionRate;

    @Column(name = "commission_amount", precision = 12, scale = 2)
    private BigDecimal commissionAmount;

    @Column(name = "subtotal", precision = 14, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<OrderLineEntity> lines = new HashSet<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<OrderEventLogEntity> eventLogs = new HashSet<>();

    public void recordEvent(OrderStatus newStatus, OrderEventActorType actorType, UserSnapshotEntity actor) {
        var event = new OrderEventLogEntity();
        event.setOrder(this);
        event.setActorType(actorType);
        event.setActorUserSnapshot(actor);
        event.setEventType(newStatus.name());
        eventLogs.add(event);
    }

    @PrePersist
    void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        if (orderNumber == null) {
            orderNumber = "BV-" + UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT);
        }
        this.createdAt = now;
        this.updatedAt = now;
        if (this.currency == null) {
            this.currency = "MAD";
        }
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}