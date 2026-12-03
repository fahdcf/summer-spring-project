package com.b2bvista.backend.commerce.api;

import com.b2bvista.backend.commerce.application.CheckoutService;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.infrastructure.security.RequireOrganizationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/establishment/checkout")
@RequireOrganizationType(OrganizationType.ESTABLISHMENT)
public class CheckoutController {
    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping
    public ResponseEntity<Receipt> checkout(
            @RequestHeader("Idempotency-Key") UUID key,
            @Valid @RequestBody(required = false) Request request
    ) {
        CheckoutService.Result result = checkoutService.checkout(key, request);
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED).body(result.receipt());
    }

    public record Request(@Size(max = 1000) String notes, OffsetDateTime cartUpdatedAt) {}

    public record Receipt(UUID groupId, BigDecimal total, String currency, List<PlacedOrder> orders) {}

    public record PlacedOrder(UUID id, String number, UUID supplierId, BigDecimal subtotal) {}
}
