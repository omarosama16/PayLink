package com.paylink.backend.features.agentcommission.infrastructure.persistence;

import com.paylink.backend.features.agentcommission.application.CommissionAccountingService;
import com.paylink.backend.features.customer.application.AgentCommissionEligibilityQuery;
import com.paylink.backend.features.feeconfig.application.CommissionRateProvider;
import com.paylink.backend.features.paymentprocessing.application.PaymentCommissionDetails;
import com.paylink.backend.features.paymentprocessing.application.PaymentCommissionQuery;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.wallet.application.WalletCommissionCreditPort;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommissionAccountingAdapter implements CommissionAccountingService {
    private final PaymentCommissionQuery payments;
    private final AgentCommissionEligibilityQuery agents;
    private final CommissionRateProvider rates;
    private final WalletCommissionCreditPort wallet;

    public CommissionAccountingAdapter(PaymentCommissionQuery payments,
            AgentCommissionEligibilityQuery agents, CommissionRateProvider rates,
            WalletCommissionCreditPort wallet) {
        this.payments = payments;
        this.agents = agents;
        this.rates = rates;
        this.wallet = wallet;
    }

    @Override
    @Transactional
    public BigDecimal creditIfEligible(String paymentReference) {
        PaymentCommissionDetails payment = payments.findCommissionDetails(paymentReference)
            .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentReference));
        if (payment.state() != PaymentState.Completed || payment.agentCustomerId() == null
                || !agents.isActiveAgent(payment.agentCustomerId())) return BigDecimal.ZERO.setScale(2);
        BigDecimal rate = rates.getCommissionRate();
        if (rate == null || rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0)
            throw new IllegalStateException("Configured commission rate must be between 0 and 1");
        BigDecimal amount = payment.fee().multiply(rate).setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() == 0) return amount;
        boolean credited = wallet.creditCommission(payment.agentCustomerId(), payment.paymentId(), amount,
            "COMMISSION:" + payment.reference());
        return credited ? amount : BigDecimal.ZERO.setScale(2);
    }
}
