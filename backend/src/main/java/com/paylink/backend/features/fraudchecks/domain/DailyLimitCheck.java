package com.paylink.backend.features.fraudchecks.domain;

import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.paymentprocessing.domain.Payment;

public class DailyLimitCheck extends FraudCheckHandler {
    private final FeeAndLimitConfig config;

    public DailyLimitCheck(FeeAndLimitConfig config) {
        this.config = config;
    }

    /** TODO: Sum today's eligible bill amounts in Africa/Cairo and enforce the customer's level limit. */
    @Override
    protected FraudCheckResult evaluate(Payment payment, Customer customer, Wallet wallet) {
        throw new UnsupportedOperationException("Daily limit check skeleton");
    }
}
