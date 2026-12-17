package com.paylink.backend.features.fraudchecks.domain;

import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.math.BigDecimal;
import java.time.ZoneId;

public class DailyLimitCheck extends FraudCheckHandler {
    private final FeeAndLimitConfig config;
    private final BigDecimal spentToday;

    public DailyLimitCheck(FeeAndLimitConfig config) {
        this(config, BigDecimal.ZERO);
    }

    public DailyLimitCheck(FeeAndLimitConfig config, BigDecimal spentToday) {
        this.config = config;
        this.spentToday = spentToday == null ? BigDecimal.ZERO : spentToday;
    }

    /** TODO: Sum today's eligible bill amounts in Africa/Cairo and enforce the customer's level limit. */
    @Override
    protected FraudCheckResult evaluate(Payment payment, Customer customer, Wallet wallet) {
        BigDecimal limit = config.dailyLimits().get(customer.getVerificationLevel());
        if (limit == null) throw new IllegalStateException("Daily payment limit is not configured");
        BigDecimal total = spentToday.add(payment.getAmount());
        if (total.compareTo(limit) > 0)
            return new FraudCheckResult(false, "Daily payment limit of " + limit + " would be exceeded");
        return allowedResult();
    }
}
