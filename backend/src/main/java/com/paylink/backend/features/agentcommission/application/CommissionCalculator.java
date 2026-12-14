package com.paylink.backend.features.agentcommission.application;

import com.paylink.backend.features.customer.domain.Agent;
import com.paylink.backend.features.wallet.domain.LedgerEntry;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.math.BigDecimal;

public class CommissionCalculator {
    private final FeeAndLimitConfig config;

    public CommissionCalculator(FeeAndLimitConfig config) {
        this.config = config;
    }

    /** TODO: Calculate the configured commission rate using exact decimal arithmetic. */
    public BigDecimal calculateCommission(BigDecimal serviceFee) {
        throw new UnsupportedOperationException("Commission calculation skeleton");
    }

    /** TODO: Credit commission only once after completion; failed and zero-fee payments earn none. */
    public LedgerEntry creditOnCompletion(Payment payment, Agent agent, Wallet wallet) {
        throw new UnsupportedOperationException("Commission credit skeleton");
    }
}
