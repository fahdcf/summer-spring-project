package com.b2bvista.backend.commerce.application;

import com.b2bvista.backend.commerce.api.CommissionController.Report;
import com.b2bvista.backend.commerce.api.CommissionController.Row;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class PlatformCommissionService {
    private final JdbcTemplate jdbc;

    public PlatformCommissionService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public BigDecimal currentRate() {
        return jdbc.queryForObject(
                "SELECT CAST(value AS NUMERIC) FROM platform_settings WHERE key = 'commission_rate'",
                BigDecimal.class);
    }

    @Transactional(readOnly = true)
    public Report report(LocalDate from, LocalDate through) {
        requireAdmin();
        LocalDate end = through == null ? LocalDate.now(ZoneOffset.UTC) : through;
        LocalDate start = from == null ? end.minusDays(29) : from;
        if (end.isBefore(start) || start.getYear() < 1900 || end.getYear() > 9999) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_DATE_RANGE");
        }
        var rows = jdbc.query("""
                SELECT supplier.id, supplier.name, o.commission_status, o.currency,
                       count(*) AS order_count, sum(o.commission_amount) AS amount
                FROM orders o JOIN organizations supplier ON supplier.id = o.supplier_organization_id
                WHERE o.created_at >= ? AND o.created_at < ? AND o.commission_amount IS NOT NULL
                GROUP BY supplier.id, supplier.name, o.commission_status, o.currency
                ORDER BY supplier.name, o.commission_status, o.currency
                """, (row, index) -> new Row(row.getObject("id", UUID.class), row.getString("name"),
                        row.getString("commission_status"), row.getString("currency"),
                        row.getLong("order_count"), row.getBigDecimal("amount")),
                start.atStartOfDay().atOffset(ZoneOffset.UTC), end.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC));
        return new Report(currentRate(), start, end, rows);
    }

    @Transactional
    public BigDecimal updateRate(BigDecimal rate) {
        var admin = requireAdmin();
        jdbc.update("""
                UPDATE platform_settings SET value = ?, updated_by = ?, updated_at = NOW()
                WHERE key = 'commission_rate'
                """, rate.toPlainString(), admin.userId());
        return rate;
    }

    private TenantData requireAdmin() {
        var tenant = TenantContext.getTenantData();
        if (tenant == null || tenant.userId() == null || tenant.role() != UserRole.SUPERADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "SUPERADMIN_REQUIRED");
        }
        return tenant;
    }
}
