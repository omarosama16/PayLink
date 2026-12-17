package com.paylink.backend.features.paymentprocessing.application;

import com.paylink.backend.features.paymentprocessing.domain.RetryPolicy;
import java.util.UUID;

public class RetryCommand {
    private final UUID paymentId;
    private final RetryPolicy policy;

    public RetryCommand(UUID paymentId, RetryPolicy policy) {
        this.paymentId = paymentId;
        this.policy = policy;
    }

    /** TODO: Load the payment, retry only Unknown outcomes, and stop after the configured attempts. */
    public void execute() {
        throw new UnsupportedOperationException("Retry scheduler skeleton");
    }
}
