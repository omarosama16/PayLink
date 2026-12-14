package com.paylink.backend.features.fraudchecks.domain;

import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.features.paymentprocessing.domain.Payment;

public class BlockedAccountCheck extends FraudCheckHandler {
    /** TODO: Reject customers blocked by support or until their velocity block expires. */
    @Override
    protected FraudCheckResult evaluate(Payment payment, Customer customer, Wallet wallet) {
        throw new UnsupportedOperationException("Blocked-account check skeleton");
    }
}
