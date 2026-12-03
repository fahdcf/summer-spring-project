package com.b2bvista.backend.domain.model.enums;

/**
 * Lifecycle states of an order (one per supplier within an order group).
 * Mirrors the {@code chk_orders_status} CHECK constraint defined in
 * V010__create_commerce_tables.sql.
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    IN_PREPARATION,
    SHIPPED,
    DELIVERED,
    COMPLETED,
    CANCELLED
}