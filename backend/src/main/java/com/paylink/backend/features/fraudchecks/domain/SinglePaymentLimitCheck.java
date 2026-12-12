package com.paylink.backend.features.fraudchecks.domain;

import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.paymentprocessing.domain.Payment;

public class SinglePaymentLimitCheck extends FraudCheckHandler {
    private final FeeAndLimitConfig config;

    public SinglePaymentLimitCheck(FeeAndLimitConfig config) {
        this.config = config;
    }

    /** TODO: Enforce configured bill-amount minimum and maximum, returning a clear rejection reason. */
    @Override
    protected FraudCheckResult evaluate(Payment payment, Customer customer, Wallet wallet) {
        throw new UnsupportedOperationException("Single-payment limit check skeleton");
    }
}
