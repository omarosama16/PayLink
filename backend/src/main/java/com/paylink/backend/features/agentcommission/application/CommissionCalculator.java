package com.paylink.backend.features.agentcommission.application;

import com.paylink.backend.features.customer.domain.Agent;
import com.paylink.backend.features.wallet.domain.LedgerEntry;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.feeconfig.application.FeeConfigurationService;
import com.paylink.backend.features.wallet.application.WalletService;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
public class CommissionCalculator {
    private final FeeConfigurationService configurations;
    private final WalletService wallets;

    public CommissionCalculator(FeeConfigurationService configurations,
                                WalletService wallets) {
        this.configurations = configurations;
        this.wallets = wallets;
    }

    /** TODO: Calculate the configured commission rate using exact decimal arithmetic. */
    public BigDecimal calculateCommission(BigDecimal serviceFee) {
        if (serviceFee == null || serviceFee.signum() < 0) throw new IllegalArgumentException("Service fee cannot be negative");
        return serviceFee.multiply(configurations.getActiveConfiguration().commissionRate())
            .setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /** TODO: Credit commission only once after completion; failed and zero-fee payments earn none. */
    public LedgerEntry creditOnCompletion(Payment payment, Agent agent, Wallet wallet) {
        if (payment == null || agent == null || wallet == null) throw new IllegalArgumentException("Payment, agent, and wallet are required");
        if (payment.getCurrentState() != PaymentState.Completed) throw new IllegalStateException("Commission is paid only for completed payments");
        BigDecimal commission = calculateCommission(payment.getFee());
        if (commission.signum() == 0) return null;
        return wallet.creditCommission(commission, payment.getReference());
    }

    public LedgerEntry creditOnCompletion(Payment payment, java.util.UUID agentId) {
        if (payment == null || payment.getCurrentState() != PaymentState.Completed)
            throw new IllegalStateException("Commission is paid only for completed payments");
        if (agentId == null) return null;
        BigDecimal commission = calculateCommission(payment.getFee());
        return commission.signum() == 0 ? null : wallets.creditCommission(agentId, commission, payment.getReference());
    }
}
