package com.paylink.backend.features.feeconfig.infrastructure.persistence;

import com.paylink.backend.features.feeconfig.application.CommissionRateProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
public class CommissionRateQueryAdapter implements CommissionRateProvider {
    private final JdbcTemplate jdbc;
    public CommissionRateQueryAdapter(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    @Override public BigDecimal getCommissionRate() {
        return jdbc.query("select commission_rate from fee_and_limit_config order by updated_at desc limit 1",
            rs -> rs.next() ? rs.getBigDecimal(1) : new BigDecimal("0.4000"));
    }
}
