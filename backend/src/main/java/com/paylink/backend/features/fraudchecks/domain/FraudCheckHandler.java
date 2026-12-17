package com.paylink.backend.features.fraudchecks.domain;

import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.features.paymentprocessing.domain.Payment;

public abstract class FraudCheckHandler {
    private FraudCheckHandler next;

    /** TODO: Configure the next check in the chain while preventing accidental cycles. */
    public FraudCheckHandler setNext(FraudCheckHandler next) {
        if (next == this) throw new IllegalArgumentException("A fraud check cannot link to itself");
        for (FraudCheckHandler item = next; item != null; item = item.next) {
            if (item == this) throw new IllegalArgumentException("Fraud check chain cannot contain a cycle");
        }
        this.next = next;
        return next;
    }

    /** TODO: Keep fail-fast chain behavior and preserve the first rejection reason. */
    public final FraudCheckResult check(Payment payment, Customer customer, Wallet wallet) {
        if (payment == null || customer == null || wallet == null)
            throw new IllegalArgumentException("Payment, customer, and wallet are required for fraud checks");
        FraudCheckResult result = evaluate(payment, customer, wallet);
        if (result == null) throw new IllegalStateException("Fraud check returned no result");
        if (!result.allowed()) {
            return result;
        }
        return next == null ? allowedResult() : next.check(payment, customer, wallet);
    }

    /** TODO: Evaluate this rule without mutating payment or wallet state. */
    protected abstract FraudCheckResult evaluate(Payment payment, Customer customer, Wallet wallet);

    public static FraudCheckResult allowedResult() {
        return new FraudCheckResult(true, null);
    }
}
