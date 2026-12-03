package com.b2bvista.backend.infrastructure.persistence.commerce;

import com.b2bvista.backend.domain.model.enums.OrderEventActorType;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JPA entity for an order event audit log entry (table {@code order_event_logs}).
 * Append-only: deleting the referenced order or actor snapshot is restricted
 * (ON DELETE RESTRICT).
 */
@Entity
@Table(name = "order_event_logs")
@Getter
@Setter
@NoArgsConstructor
public class OrderEventLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private OrderEntity order;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_type", nullable = false, length = 20)
    private OrderEventActorType actorType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_user_snapshot_id")
    private UserSnapshotEntity actorUserSnapshot;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void prePersist() {
        this.createdAt = OffsetDateTime.now();
    }
}