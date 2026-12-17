package com.paylink.backend.features.customer.infrastructure.persistence;

import com.paylink.backend.features.customer.application.AgentCommissionEligibilityQuery;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
public class AgentCommissionEligibilityAdapter implements AgentCommissionEligibilityQuery {
    private final JdbcTemplate jdbc;
    public AgentCommissionEligibilityAdapter(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @Override public boolean isActiveAgent(UUID customerId) {
        java.util.List<Boolean> rows = jdbc.query("select active from agents where customer_id = ?",
            (rs, rowNum) -> rs.getBoolean(1), customerId);
        return !rows.isEmpty() && Boolean.TRUE.equals(rows.get(0));
    }
}
