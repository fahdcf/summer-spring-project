package com.b2bvista.backend.infrastructure.persistence.commerce;

import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JPA entity for an immutable product snapshot (table {@code product_snapshots}).
 * <p>
 * This table is INSERT-only by design (ADR-005 traceability): there is no soft
 * delete column and callers should treat persisted rows as immutable. The
 * {@code @Setter} is provided only for the persistence provider's hydration;
 * business code must not mutate an existing snapshot.
 */
@Entity
@Table(name = "product_snapshots")
@Getter
@Setter
@NoArgsConstructor
public class ProductSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "source_product_id", nullable = false)
    private UUID sourceProductId;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "name", length = 255)
    private String name;

    @Column(name = "slug", length = 255)
    private String slug;

    @Column(name = "sku", length = 255)
    private String sku;

    @Column(name = "base_price", precision = 12, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "currency", length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit", length = 20)
    private ProductUnit unit;

    @Enumerated(EnumType.STRING)
    @Column(name = "publication_status", length = 20)
    private PublicationStatus publicationStatus;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void prePersist() {
        this.createdAt = OffsetDateTime.now();
    }
}