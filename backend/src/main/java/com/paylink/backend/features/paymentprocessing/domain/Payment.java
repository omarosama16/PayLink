package com.paylink.backend.features.paymentprocessing.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Payment {
    private UUID id;
    private String reference;
    private String idempotencyKey;
    private BigDecimal amount;
    private BigDecimal fee;
    private BigDecimal totalAmount;
    private PaymentState currentState = PaymentState.Initiated;
    private final List<PaymentTransition> transitions = new ArrayList<>();
    private Instant createdAt;

    public Payment() {}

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
        Payment payment = new Payment();
        payment.id = id;
        payment.reference = reference;
        payment.idempotencyKey = idempotencyKey;
        payment.amount = amount;
        payment.fee = fee;
        payment.totalAmount = totalAmount;
        payment.currentState = currentState;
        payment.transitions.addAll(transitions);
        payment.createdAt = createdAt;
        return payment;
    }

    public UUID getId() { return id; }
    public String getReference() { return reference; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getFee() { return fee; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public PaymentState getCurrentState() { return currentState; }
    public List<PaymentTransition> getTransitions() { return List.copyOf(transitions); }
    public Instant getCreatedAt() { return createdAt; }

    /** TODO: Move from Initiated to FundsHeld and record the transition timestamp. */
    public PaymentTransition holdFunds() {
        throw new UnsupportedOperationException("Initiated/FundsHeld state skeleton");
    }

    /** TODO: Move from FundsHeld to SentToBiller after the wallet hold succeeds. */
    public PaymentTransition sendToBiller() {
        throw new UnsupportedOperationException("FundsHeld/SentToBiller state skeleton");
    }

    /** TODO: Move from SentToBiller to Completed; ignore duplicate terminal callbacks. */
    public PaymentTransition confirm() {
        throw new UnsupportedOperationException("Biller confirmation state skeleton");
    }

    /** TODO: Move a confirmed biller failure to Failed and retain its failure reason. */
    public PaymentTransition fail() {
        throw new UnsupportedOperationException("Biller failure state skeleton");
    }

    /** TODO: Move a timed-out biller request to Unknown without releasing held funds. */
    public PaymentTransition markUnknown() {
        throw new UnsupportedOperationException("Unknown timeout state skeleton");
    }

    /** TODO: Move a rejected request to Rejected and record the rejection reason. */
    public PaymentTransition reject() {
        throw new UnsupportedOperationException("Rejected state skeleton");
    }

    /** TODO: Move only an eligible Failed payment to Refunded after ledger compensation. */
    public PaymentTransition refund() {
        throw new UnsupportedOperationException("Failed/Refunded state skeleton");
    }
}
