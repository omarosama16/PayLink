package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import com.paylink.backend.features.paymentprocessing.application.DailyPaymentReport;
import com.paylink.backend.features.paymentprocessing.application.port.PaymentReportRepository;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPaymentReportRepository implements PaymentReportRepository {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Africa/Cairo");
    private final JdbcTemplate jdbc;

    public JdbcPaymentReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public DailyPaymentReport dailyTotals(LocalDate date) {
        var start = date.atStartOfDay(BUSINESS_ZONE).toInstant();
        var end = date.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        Timestamp startTimestamp = Timestamp.from(start);
        Timestamp endTimestamp = Timestamp.from(end);

        Long paymentCount = jdbc.queryForObject(
            "select count(*) from payments where current_state = 'Completed' and created_at >= ? and created_at < ?",
            Long.class, startTimestamp, endTimestamp);
        BigDecimal fees = sumLedger("FEE_INCOME", startTimestamp, endTimestamp);
        BigDecimal commissions = sumLedger("COMMISSION", startTimestamp, endTimestamp);

        Map<String, Long> failures = new LinkedHashMap<>();
        jdbc.query("""
            select b.code, count(distinct p.id)
              from payments p
              join payment_transitions t on t.payment_id = p.id
              join services s on s.id = p.service_id
              join billers b on b.id = s.biller_id
             where t.to_state = 'Failed' and t.occurred_at >= ? and t.occurred_at < ?
             group by b.code order by b.code
            """, (RowCallbackHandler) result -> failures.put(result.getString(1), result.getLong(2)),
            startTimestamp, endTimestamp);

        return new DailyPaymentReport(date, paymentCount == null ? 0 : paymentCount,
            fees, commissions, failures);
    }

    private BigDecimal sumLedger(String type, Timestamp start, Timestamp end) {
        BigDecimal total = jdbc.queryForObject(
            "select coalesce(sum(amount), 0) from ledger_entries where type = ? and created_at >= ? and created_at < ?",
            BigDecimal.class, type, start, end);
        return total == null ? BigDecimal.ZERO : total;
    }
}
