package com.paylink.backend.features.paymentprocessing.application;

import com.paylink.backend.features.paymentprocessing.domain.RetryPolicy;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

public class RetryCommand {
    private final UUID paymentId;
    private final int attempt;
    private final RetryPolicy policy;
    private final PaymentRetryOperation operation;

    public RetryCommand(UUID paymentId, int attempt, RetryPolicy policy, PaymentRetryOperation operation) {
        this.paymentId = Objects.requireNonNull(paymentId, "paymentId is required");
        this.policy = Objects.requireNonNull(policy, "retry policy is required");
        this.operation = Objects.requireNonNull(operation, "retry operation is required");
        this.policy.delayForAttempt(attempt);
        this.attempt = attempt;
    }

    public Duration delay() { return policy.delayForAttempt(attempt); }

    /** Execute one status re-query; the scheduler uses delay() before invoking it. */
    public void execute() {
        operation.retryUnknown(paymentId);
    }

    @FunctionalInterface
    public interface PaymentRetryOperation {
        void retryUnknown(UUID paymentId);
    }
}
