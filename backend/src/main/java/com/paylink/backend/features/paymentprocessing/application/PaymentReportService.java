package com.paylink.backend.features.paymentprocessing.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentReportService {
    private final JdbcTemplate jdbc;

    public PaymentReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public DailyPaymentReport dailyTotals(LocalDate date) {
        if (date == null) throw new IllegalArgumentException("Report date is required");
        ZoneId businessZone = ZoneId.of("Africa/Cairo");
        var start = date.atStartOfDay(businessZone).toInstant();
        var end = date.plusDays(1).atStartOfDay(businessZone).toInstant();
        Long count = jdbc.queryForObject(
            "select count(*) from payments where created_at >= ? and created_at < ?",
            Long.class, Timestamp.from(start), Timestamp.from(end));
        BigDecimal fees = sumLedger(LedgerMetric.FEE, start, end);
        BigDecimal commissions = sumLedger(LedgerMetric.COMMISSION, start, end);
        Map<String, Long> failures = new LinkedHashMap<>();
        jdbc.query("""
            select b.code, count(distinct p.id)
              from payments p
              join payment_transitions t on t.payment_id = p.id
              join services s on s.id = p.service_id
              join billers b on b.id = s.biller_id
             where t.to_state = 'Failed' and t.occurred_at >= ? and t.occurred_at < ?
             group by b.code order by b.code
            """, (RowCallbackHandler) rs -> failures.put(rs.getString(1), rs.getLong(2)),
            Timestamp.from(start), Timestamp.from(end));
        return new DailyPaymentReport(date, count == null ? 0 : count, fees, commissions, failures);
    }

    private BigDecimal sumLedger(LedgerMetric metric, java.time.Instant start, java.time.Instant end) {
        BigDecimal total = jdbc.queryForObject(
            "select coalesce(sum(amount), 0) from ledger_entries where type = ? and created_at >= ? and created_at < ?",
            BigDecimal.class, metric.type, Timestamp.from(start), Timestamp.from(end));
        return total == null ? BigDecimal.ZERO : total;
    }

    private enum LedgerMetric {
        FEE("FEE_INCOME"), COMMISSION("COMMISSION");
        private final String type;
        LedgerMetric(String type) { this.type = type; }
    }
}
