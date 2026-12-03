package com.b2bvista.backend.domain.model.enums;

/**
 * Settlement state of the platform commission associated with an order.
 * Mirrors the {@code chk_orders_commission_status} CHECK constraint defined in
 * V010__create_commerce_tables.sql.
 */
public enum CommissionStatus {
    PENDING,
    CALCULATED,
    DUE,
    PAID,
    WAIVED,
    FAILED,
    EARNED,
    CANCELLED
}