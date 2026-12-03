package com.b2bvista.backend.domain.model.enums;

/**
 * Supported product units for B2B catalogue items.
 * <p>
 * This enum documents the intended unit vocabulary. It is not yet mapped to a
 * database column — no {@code unit} column exists in the current Flyway schema.
 * When the {@code products} table gains a {@code unit} column, this enum should
 * be persisted using {@code @Enumerated(EnumType.STRING)}.
 */
public enum ProductUnit {
    /** Kilogram */
    KG,
    /** Gram */
    G,
    /** Litre */
    L,
    /** Millilitre */
    ML,
    /** Individual piece */
    PIECE,
    /** Box */
    BOX,
    /** Pack */
    PACK,
    /** Bottle */
    BOTTLE,
    /** Bag */
    BAG
}
