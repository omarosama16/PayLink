package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_transitions")
public class PaymentTransitionEntity {
    @Id
    private UUID id;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_state", nullable = false, length = 30)
    private PaymentState fromState;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_state", nullable = false, length = 30)
    private PaymentState toState;

    @Column(nullable = false, length = 100)
    private String event;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected PaymentTransitionEntity() {}

    public PaymentTransitionEntity(UUID id, UUID paymentId, PaymentState fromState, PaymentState toState,
                                   String event, Instant occurredAt) {
        this.id = id;
        this.paymentId = paymentId;
        this.fromState = fromState;
        this.toState = toState;
        this.event = event;
        this.occurredAt = occurredAt;
    }

    public UUID getId() { return id; }
    public UUID getPaymentId() { return paymentId; }
    public PaymentState getFromState() { return fromState; }
    public PaymentState getToState() { return toState; }
    public String getEvent() { return event; }
    public Instant getOccurredAt() { return occurredAt; }
}
