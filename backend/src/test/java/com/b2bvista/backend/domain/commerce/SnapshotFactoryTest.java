package com.b2bvista.backend.domain.commerce;

import com.b2bvista.backend.domain.commerce.model.ProductSnapshot;
import com.b2bvista.backend.domain.commerce.model.UserSnapshot;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.User;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link SnapshotFactory}.
 * <p>
 * Verifies that value fields are correctly flattened from the live {@link Product}
 * / {@link User} domain records into the immutable {@link ProductSnapshot} /
 * {@link UserSnapshot} records, and that no reference to the live entity is
 * retained (the snapshot is a self-contained, independent value object).
 */
class SnapshotFactoryTest {

    private static final OffsetDateTime NOW = OffsetDateTime.now();

    @Test
    void createProductSnapshotFlattensAllValueFields() {
        UUID id = UUID.randomUUID();
        UUID org = UUID.randomUUID();
        Product product = new Product(
                id, org, "Widget", "widget", "SKU-1",
                new BigDecimal("19.99"), "MAD", ProductUnit.PIECE,
                PublicationStatus.PUBLISHED, true, false,
                "http://img.example/widget.png", NOW, NOW);

        ProductSnapshot snapshot = SnapshotFactory.createProductSnapshot(product);

        // id left null so the persistence layer assigns it
        assertNull(snapshot.id(), "snapshot id must be null for persistence to assign");
        assertNotNull(snapshot.capturedAt(), "capturedAt must be set");

        // flattened value fields
        assertEquals(id, snapshot.sourceProductId());
        assertEquals(org, snapshot.organizationId());
        assertEquals("Widget", snapshot.name());
        assertEquals("widget", snapshot.slug());
        assertEquals("SKU-1", snapshot.sku());
        assertEquals(0, new BigDecimal("19.99").compareTo(snapshot.basePrice()));
        assertEquals("MAD", snapshot.currency());
        assertEquals(ProductUnit.PIECE, snapshot.unit());
        assertEquals(PublicationStatus.PUBLISHED, snapshot.publicationStatus());
        assertEquals("http://img.example/widget.png", snapshot.imageUrl());
    }

    @Test
    void createUserSnapshotFlattensAllValueFields() {
        UUID id = UUID.randomUUID();
        UUID org = UUID.randomUUID();
        User user = new User(
                id, "clerk_abc123", org, UserRole.MANAGER, "fr",
                UserStatus.ACTIVE, false, NOW, NOW);

        UserSnapshot snapshot = SnapshotFactory.createUserSnapshot(user);

        assertNull(snapshot.id());
        assertNotNull(snapshot.capturedAt());

        assertEquals(id, snapshot.sourceUserId());
        assertEquals(org, snapshot.organizationId());
        assertEquals("clerk_abc123", snapshot.clerkUserId());
        assertEquals(UserRole.MANAGER, snapshot.role());
        assertEquals("fr", snapshot.preferredLocale());
        assertEquals(UserStatus.ACTIVE, snapshot.status());
    }

    @Test
    void snapshotsAreIndependentValueObjectsNotLiveReferences() {
        UUID id = UUID.randomUUID();
        Product product = new Product(
                id, UUID.randomUUID(), "P", "p", "S",
                new BigDecimal("1.00"), "MAD", ProductUnit.BOX,
                PublicationStatus.DRAFT, true, false, null, NOW, NOW);

        ProductSnapshot snapshot = SnapshotFactory.createProductSnapshot(product);

        // the snapshot is a distinct value object, never the same instance as the live record
        assertNotSame(product, snapshot);
        // it still carries the source identity so the snapshot can be traced back
        assertEquals(id, snapshot.sourceProductId());
    }

    @Test
    void createProductSnapshotRejectsNull() {
        assertThrows(IllegalArgumentException.class,
                () -> SnapshotFactory.createProductSnapshot(null));
    }

    @Test
    void createUserSnapshotRejectsNull() {
        assertThrows(IllegalArgumentException.class,
                () -> SnapshotFactory.createUserSnapshot(null));
    }

    @Test
    void explicitIdOverloadAssignsGivenIdentifier() {
        UUID id = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        Product product = new Product(
                productId, UUID.randomUUID(), "P", "p", "S",
                new BigDecimal("1.00"), "MAD", ProductUnit.BAG,
                PublicationStatus.PUBLISHED, true, false, null, NOW, NOW);

        ProductSnapshot snapshot = SnapshotFactory.createProductSnapshot(id, product);

        assertEquals(id, snapshot.id());
        assertEquals(productId, snapshot.sourceProductId());
    }
}