package com.paylink.backend.features.fraudchecks.domain;

import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.time.Instant;

public class BlockedAccountCheck extends FraudCheckHandler {
    /** Reject customers with an active support or velocity block. */
    @Override
    protected FraudCheckResult evaluate(Payment payment, Customer customer, Wallet wallet) {
        return customer.isBlockedAt(Instant.now())
            ? new FraudCheckResult(false, "Account is blocked") : allowedResult();
    }
}
