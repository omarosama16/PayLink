package com.paylink.backend.features.fraudchecks.domain;

import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.time.Duration;

public class VelocityCheck extends FraudCheckHandler {
    private final FeeAndLimitConfig config;
    private final long recentAttempts;

    public VelocityCheck(FeeAndLimitConfig config) {
        this(config, 0);
    }

    public VelocityCheck(FeeAndLimitConfig config, long recentAttempts) {
        this.config = config;
        this.recentAttempts = recentAttempts;
    }

    /** TODO: Count all attempts in the configured rolling window and block after the threshold. */
    @Override
    protected FraudCheckResult evaluate(Payment payment, Customer customer, Wallet wallet) {
        if (recentAttempts >= config.velocityPaymentThreshold())
            return new FraudCheckResult(false, "Payment velocity limit exceeded; account blocked temporarily",
                config.velocityBlockDuration());
        return allowedResult();
    }
}
