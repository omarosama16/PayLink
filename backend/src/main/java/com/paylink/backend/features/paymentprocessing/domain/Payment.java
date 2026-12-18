package com.paylink.backend.features.paymentprocessing.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Map;

public class Payment {
    private UUID id;
    private String reference;
    private String idempotencyKey;
    private String accountReference;
    private Map<String, String> accountFields = Map.of();
    private BigDecimal amount;
    private BigDecimal fee;
    private BigDecimal totalAmount;
    private PaymentState currentState = PaymentState.Initiated;
    private String outcomeReason;
    private final List<PaymentTransition> transitions = new ArrayList<>();
    private Instant createdAt;
    private int retryCount;
    private Instant nextRetryAt;

    public Payment() {}

    public static Payment initiate(
        UUID id, String reference, String idempotencyKey,
        BigDecimal amount, BigDecimal fee, Instant createdAt
    ) {
        return initiate(id, reference, idempotencyKey, amount, fee, null, Map.of(), createdAt);
    }

    public static Payment initiate(
        UUID id, String reference, String idempotencyKey,
        BigDecimal amount, BigDecimal fee, String accountReference, Instant createdAt
    ) {
        return initiate(id, reference, idempotencyKey, amount, fee, accountReference, Map.of(), createdAt);
    }

    public static Payment initiate(UUID id, String reference, String idempotencyKey, BigDecimal amount,
                                   BigDecimal fee, String accountReference, Map<String, String> accountFields,
                                   Instant createdAt
    ) {
        if (id == null || createdAt == null) throw new IllegalArgumentException("Payment id and creation time are required");
        if (reference == null || reference.isBlank()) throw new IllegalArgumentException("Payment reference is required");
        if (idempotencyKey == null || idempotencyKey.isBlank()) throw new IllegalArgumentException("Idempotency key is required");
        if (amount == null || amount.signum() <= 0 || fee == null || fee.signum() < 0)
            throw new IllegalArgumentException("Amount must be positive and fee cannot be negative");
        Payment payment = new Payment();
        payment.id = id;
        payment.reference = reference.trim();
        payment.idempotencyKey = idempotencyKey.trim();
        payment.accountReference = accountReference == null ? null : accountReference.trim();
        payment.accountFields = accountFields == null ? Map.of() : Map.copyOf(accountFields);
        payment.amount = amount;
        payment.fee = fee;
        payment.totalAmount = amount.add(fee);
        payment.createdAt = createdAt;
        return payment;
    }

    public static Payment reconstitute(
        UUID id,
        String reference,
        String idempotencyKey,
        BigDecimal amount,
        BigDecimal fee,
        BigDecimal totalAmount,
        PaymentState currentState,
        List<PaymentTransition> transitions,
        Instant createdAt
    ) {
        return reconstitute(id, reference, idempotencyKey, amount, fee, totalAmount, currentState,
            transitions, createdAt, null, null, Map.of());
    }

    public static Payment reconstitute(
        UUID id, String reference, String idempotencyKey, BigDecimal amount, BigDecimal fee,
        BigDecimal totalAmount, PaymentState currentState, List<PaymentTransition> transitions,
        Instant createdAt, String outcomeReason
    ) {
        return reconstitute(id, reference, idempotencyKey, amount, fee, totalAmount, currentState,
            transitions, createdAt, outcomeReason, null, Map.of());
    }

    public static Payment reconstitute(
        UUID id, String reference, String idempotencyKey, BigDecimal amount, BigDecimal fee,
        BigDecimal totalAmount, PaymentState currentState, List<PaymentTransition> transitions,
        Instant createdAt, String outcomeReason, String accountReference
    ) {
        return reconstitute(id, reference, idempotencyKey, amount, fee, totalAmount, currentState,
            transitions, createdAt, outcomeReason, accountReference, Map.of());
    }

    public static Payment reconstitute(UUID id, String reference, String idempotencyKey, BigDecimal amount,
        BigDecimal fee, BigDecimal totalAmount, PaymentState currentState, List<PaymentTransition> transitions,
        Instant createdAt, String outcomeReason, String accountReference, Map<String, String> accountFields
    ) {
        return reconstitute(id, reference, idempotencyKey, amount, fee, totalAmount, currentState, transitions,
            createdAt, outcomeReason, accountReference, accountFields, 0, null);
    }

    public static Payment reconstitute(UUID id, String reference, String idempotencyKey, BigDecimal amount,
        BigDecimal fee, BigDecimal totalAmount, PaymentState currentState, List<PaymentTransition> transitions,
        Instant createdAt, String outcomeReason, String accountReference, Map<String, String> accountFields,
        int retryCount, Instant nextRetryAt
    ) {
        Payment payment = new Payment();
        payment.id = id;
        payment.reference = reference;
        payment.idempotencyKey = idempotencyKey;
        payment.accountReference = accountReference;
        payment.accountFields = accountFields == null ? Map.of() : Map.copyOf(accountFields);
        payment.amount = amount;
        payment.fee = fee;
        payment.totalAmount = totalAmount;
        payment.currentState = currentState;
        payment.transitions.addAll(transitions);
        payment.createdAt = createdAt;
        payment.outcomeReason = outcomeReason;
        payment.retryCount = Math.max(0, retryCount);
        payment.nextRetryAt = nextRetryAt;
        return payment;
    }

    public UUID getId() { return id; }
    public String getReference() { return reference; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getAccountReference() { return accountReference; }
    public Map<String, String> getAccountFields() { return Map.copyOf(accountFields); }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getFee() { return fee; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public PaymentState getCurrentState() { return currentState; }
    public List<PaymentTransition> getTransitions() { return List.copyOf(transitions); }
    public Instant getCreatedAt() { return createdAt; }
    public String getOutcomeReason() { return outcomeReason; }
    public int getRetryCount() { return retryCount; }
    public Instant getNextRetryAt() { return nextRetryAt; }

    /** Move from Initiated to FundsHeld after a ledger hold succeeds. */
    public PaymentTransition holdFunds() {
        return stateHandler().holdFunds(this);
    }

    /** Mark the biller request as sent after the wallet hold succeeds. */
    public PaymentTransition sendToBiller() {
        return stateHandler().sendToBiller(this);
    }

    /** Complete an in-flight payment; repeated success callbacks have no effect. */
    public PaymentTransition confirm() {
        PaymentTransition result = stateHandler().confirm(this);
        if (result != null) nextRetryAt = null;
        return result;
    }

    /** Move a confirmed biller failure to Failed and retain its reason. */
    public PaymentTransition fail() {
        return fail("Biller refused the payment");
    }

    public PaymentTransition fail(String reason) {
        PaymentTransition result = stateHandler().fail(this, reason);
        if (result != null) nextRetryAt = null;
        return result;
    }

    /** Mark a timed-out biller request Unknown without releasing held funds. */
    public PaymentTransition markUnknown() {
        return stateHandler().markUnknown(this);
    }

    /** Schedule the first Unknown status re-query using the configured retry policy. */
    public void scheduleInitialRetry(RetryPolicy policy, Instant now) {
        if (currentState != PaymentState.Unknown) return;
        this.retryCount = 0;
        this.nextRetryAt = now.plus(policy.delayForAttempt(1));
    }

    /** Record one Unknown status re-query attempt and schedule the next backoff window if allowed. */
    public void recordRetryAttempt(RetryPolicy policy, Instant now) {
        if (currentState != PaymentState.Unknown) return;
        this.retryCount++;
        int nextAttempt = this.retryCount + 1;
        this.nextRetryAt = nextAttempt <= policy.maxAttempts() ? now.plus(policy.delayForAttempt(nextAttempt)) : null;
    }

    /** Reject a request before it is sent to the biller. */
    public PaymentTransition reject() {
        return reject("Payment rejected");
    }

    public PaymentTransition reject(String reason) {
        return stateHandler().reject(this, reason);
    }

    /** Mark a failed payment Refunded after its held amount is released. */
    public PaymentTransition refund() {
        return stateHandler().refund(this);
    }

    private PaymentStateHandler stateHandler() {
        return PaymentStateHandlers.forState(currentState);
    }

    void assignOutcomeReason(String reason) {
        outcomeReason = requireReason(reason);
    }

    PaymentTransition recordTransition(PaymentState target, String event) {
        PaymentState from = currentState;
        currentState = target;
        PaymentTransition result = new PaymentTransition(UUID.randomUUID(), from, target, event, Instant.now());
        transitions.add(result);
        return result;
    }

    private static String requireReason(String reason) {
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("A reason is required");
        return reason.trim();
    }
}
