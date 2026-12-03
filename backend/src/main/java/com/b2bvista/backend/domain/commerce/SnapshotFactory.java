package com.b2bvista.backend.domain.commerce;

import com.b2bvista.backend.domain.commerce.model.ProductSnapshot;
import com.b2bvista.backend.domain.commerce.model.UserSnapshot;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.User;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Factory that produces immutable, value-flattened snapshots of live domain
 * models for commerce traceability (ADR-005).
 * <p>
 * A snapshot captures the state of a {@link Product} or {@link User} at a single
 * point in time. It copies only primitive/value fields — it never retains a
 * reference to the live entity — so the snapshot remains stable and auditable
 * after the original record changes or is deleted. Persistence of these
 * snapshots is INSERT-only (see V010__create_commerce_tables.sql).
 */
public final class SnapshotFactory {

    private SnapshotFactory() {
        // Static utility factory; not instantiable.
    }

    /**
     * Creates a {@link ProductSnapshot} by flattening the value fields of a live
     * {@link Product}. The snapshot id is left {@code null} so the persistence
     * layer can assign it, and {@code capturedAt} is set to the current instant.
     *
     * @param product the live product to snapshot; must not be {@code null}
     * @return an immutable, flattened snapshot of the product
     */
    public static ProductSnapshot createProductSnapshot(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("product must not be null");
        }
        OffsetDateTime capturedAt = OffsetDateTime.now();
        return new ProductSnapshot(
                null,
                product.id(),
                product.organizationId(),
                product.name(),
                product.slug(),
                product.sku(),
                product.basePrice(),
                product.currency(),
                product.unit(),
                product.publicationStatus(),
                product.imageUrl(),
                capturedAt
        );
    }

    /**
     * Creates a {@link UserSnapshot} by flattening the value fields of a live
     * {@link User}. The snapshot id is left {@code null} so the persistence
     * layer can assign it, and {@code capturedAt} is set to the current instant.
     *
     * @param user the live user (Clerk-linked identity) to snapshot; must not be {@code null}
     * @return an immutable, flattened snapshot of the user identity
     */
    public static UserSnapshot createUserSnapshot(User user) {
        if (user == null) {
            throw new IllegalArgumentException("user must not be null");
        }
        OffsetDateTime capturedAt = OffsetDateTime.now();
        return new UserSnapshot(
                null,
                user.id(),
                user.organizationId(),
                user.clerkUserId(),
                user.role(),
                user.preferredLocale(),
                user.status(),
                capturedAt
        );
    }

    /**
     * Overload that allows callers to supply an explicit UUID for the snapshot
     * (useful for tests or deterministic persistence).
     *
     * @param id    the snapshot identifier to assign
     * @param product the live product to snapshot; must not be {@code null}
     * @return an immutable, flattened snapshot of the product with the given id
     */
    public static ProductSnapshot createProductSnapshot(UUID id, Product product) {
        if (product == null) {
            throw new IllegalArgumentException("product must not be null");
        }
        OffsetDateTime capturedAt = OffsetDateTime.now();
        return new ProductSnapshot(
                id,
                product.id(),
                product.organizationId(),
                product.name(),
                product.slug(),
                product.sku(),
                product.basePrice(),
                product.currency(),
                product.unit(),
                product.publicationStatus(),
                product.imageUrl(),
                capturedAt
        );
    }

    /**
     * Overload that allows callers to supply an explicit UUID for the snapshot
     * (useful for tests or deterministic persistence).
     *
     * @param id   the snapshot identifier to assign
     * @param user the live user to snapshot; must not be {@code null}
     * @return an immutable, flattened snapshot of the user with the given id
     */
    public static UserSnapshot createUserSnapshot(UUID id, User user) {
        if (user == null) {
            throw new IllegalArgumentException("user must not be null");
        }
        OffsetDateTime capturedAt = OffsetDateTime.now();
        return new UserSnapshot(
                id,
                user.id(),
                user.organizationId(),
                user.clerkUserId(),
                user.role(),
                user.preferredLocale(),
                user.status(),
                capturedAt
        );
    }
}