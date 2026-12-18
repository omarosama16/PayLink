package com.paylink.backend.features.reconciliation.application;

import com.paylink.backend.features.paymentprocessing.application.PaymentOutcomeMessage;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.ReconciliationPaymentOutcomeEntity;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.ReconciliationPaymentOutcomeJpaRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReconciliationOutcomeRecorder {
    private final ReconciliationPaymentOutcomeJpaRepository outcomes;

    public ReconciliationOutcomeRecorder(ReconciliationPaymentOutcomeJpaRepository outcomes) {
        this.outcomes = outcomes;
    }

    @Transactional
    public void record(PaymentOutcomeMessage message) {
        if (message == null || message.paymentReference() == null || message.paymentReference().isBlank()
            || message.paymentState() == null || message.paymentState().isBlank())
            throw new IllegalArgumentException("A payment reference and final state are required");
        Instant occurredAt = message.occurredAt() == null ? Instant.now() : message.occurredAt();
        ReconciliationPaymentOutcomeEntity outcome = outcomes.findById(message.paymentReference())
            .map(existing -> {
                existing.updateOutcome(message.paymentState(), message.reason(), occurredAt);
                return existing;
            })
            .orElseGet(() -> new ReconciliationPaymentOutcomeEntity(message.paymentReference(),
                message.paymentState(), message.reason(), occurredAt));
        outcomes.save(outcome);
    }
}
