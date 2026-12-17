package com.paylink.backend.features.wallet.infrastructure.persistence;

import com.paylink.backend.features.wallet.application.WalletCommissionCreditPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Wallet-owned persistence adapter for appending immutable commission ledger movements. */
@Component
public class WalletCommissionCreditAdapter implements WalletCommissionCreditPort {
    private final JdbcTemplate jdbc;
    public WalletCommissionCreditAdapter(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional
    public boolean creditCommission(UUID agentCustomerId, UUID paymentId, BigDecimal amount, String reference) {
        if (agentCustomerId == null || paymentId == null || reference == null || reference.isBlank())
            throw new IllegalArgumentException("Agent, payment and commission reference are required");
        if (amount == null || amount.signum() <= 0)
            throw new IllegalArgumentException("Commission must be positive");

        List<UUID> wallets = jdbc.query("select id from wallets where customer_id = ?",
            (rs, rowNum) -> rs.getObject(1, UUID.class), agentCustomerId);
        if (wallets.isEmpty()) throw new IllegalStateException("Active agent has no wallet");

        int inserted = jdbc.update("""
            insert into ledger_entries (id, wallet_id, payment_id, type, amount, reference, created_at)
            values (?, ?, ?, 'COMMISSION', ?, ?, current_timestamp)
            on conflict (reference) where type = 'COMMISSION' do nothing
            """, UUID.randomUUID(), wallets.get(0), paymentId, amount, reference);
        return inserted == 1;
    }
}
