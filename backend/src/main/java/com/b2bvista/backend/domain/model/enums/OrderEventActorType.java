package com.b2bvista.backend.domain.model.enums;

/**
 * Origin of an order lifecycle event recorded in the audit trail.
 * Mirrors the {@code chk_order_event_logs_actor_type} CHECK constraint defined
 * in V010__create_commerce_tables.sql.
 */
public enum OrderEventActorType {
    SYSTEM,
    BUYER,
    SUPPLIER,
    ADMIN,
    WEBHOOK
}