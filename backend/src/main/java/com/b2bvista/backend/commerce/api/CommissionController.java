package com.b2bvista.backend.commerce.api;

import com.b2bvista.backend.commerce.application.PlatformCommissionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/commission")
public class CommissionController {
    private final PlatformCommissionService commission;

    public CommissionController(PlatformCommissionService commission) {
        this.commission = commission;
    }

    @GetMapping
    public Report report(@RequestParam(required = false) LocalDate from,
                         @RequestParam(required = false) LocalDate through) {
        return commission.report(from, through);
    }

    @PutMapping("/rate")
    public Rate update(@Valid @RequestBody Rate request) {
        return new Rate(commission.updateRate(request.rate()));
    }

    public record Rate(@NotNull @DecimalMin("0") @DecimalMax("1")
                       @Digits(integer = 1, fraction = 6) BigDecimal rate) {}

    public record Report(BigDecimal rate, LocalDate from, LocalDate through, List<Row> rows) {}

    public record Row(UUID supplierId, String supplierName, String status, String currency,
                      long orderCount, BigDecimal amount) {}
}
