package com.b2bvista.backend.commerce.api;

import com.b2bvista.backend.domain.model.enums.ProductUnit;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record CartResponse(
        UUID id,
        List<SupplierCartGroup> suppliers,
        BigDecimal totalAmount,
        String currency,
        int totalItems,
        OffsetDateTime updatedAt
) {
    public record SupplierCartGroup(
            UUID supplierOrgId,
            String supplierName,
            List<CartLine> lines,
            BigDecimal subtotal,
            String currency
    ) {
    }

    public record CartLine(
            UUID id,
            UUID productId,
            String title,
            String imageUrl,
            BigDecimal unitPrice,
            String currency,
            ProductUnit unit,
            int quantity,
            BigDecimal lineTotal
    ) {
    }
}
