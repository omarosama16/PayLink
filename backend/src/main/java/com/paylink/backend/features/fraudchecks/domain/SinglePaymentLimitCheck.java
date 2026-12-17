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
        if (payment.getAmount().compareTo(config.minSinglePaymentAmount()) < 0)
            return new FraudCheckResult(false, "Payment amount is below the minimum of " + config.minSinglePaymentAmount());
        if (payment.getAmount().compareTo(config.maxSinglePaymentAmount()) > 0)
            return new FraudCheckResult(false, "Payment amount exceeds the maximum of " + config.maxSinglePaymentAmount());
        return allowedResult();
    }
}
