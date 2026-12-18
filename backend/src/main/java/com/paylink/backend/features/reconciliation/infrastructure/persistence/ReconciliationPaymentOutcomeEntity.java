package com.paylink.backend.features.reconciliation.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;

@Entity
@Table(name = "reconciliation_payment_outcomes")
@Getter
public class ReconciliationPaymentOutcomeEntity {
    @Id
    @Column(name = "payment_reference", length = 150)
    private String paymentReference;
    @Column(name = "payment_state", nullable = false, length = 32)
    private String paymentState;
    @Column(name = "outcome_reason")
    private String reason;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected ReconciliationPaymentOutcomeEntity() {}

    public ReconciliationPaymentOutcomeEntity(String paymentReference, String paymentState, String reason,
                                             Instant occurredAt) {
        this.paymentReference = paymentReference;
        this.paymentState = paymentState;
        this.reason = reason;
        this.occurredAt = occurredAt;
    }

    public void updateOutcome(String state, String outcomeReason, Instant at) {
        paymentState = state;
        reason = outcomeReason;
        occurredAt = at;
    }
}
