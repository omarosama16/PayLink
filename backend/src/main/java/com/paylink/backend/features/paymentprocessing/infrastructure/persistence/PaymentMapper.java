package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentTransition;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {
    public Payment toDomain(PaymentEntity entity) {
        return toDomain(entity, List.of());
    }

    public Payment toDomain(PaymentEntity entity, List<PaymentTransition> transitions) {
        return Payment.reconstitute(
            entity.getId(),
            entity.getReference(),
            entity.getIdempotencyKey(),
            entity.getAmount(),
            entity.getFee(),
            entity.getTotalAmount(),
            entity.getCurrentState(),
            transitions,
            entity.getCreatedAt(),
            entity.getOutcomeReason(),
            entity.getAccountReference(),
            entity.getAccountFields(),
            entity.getRetryCount(),
            entity.getNextRetryAt()
        );
    }

    public PaymentTransition toDomain(PaymentTransitionEntity entity) {
        return new PaymentTransition(entity.getId(), entity.getFromState(), entity.getToState(),
            entity.getEvent(), entity.getOccurredAt());
    }

    public PaymentTransitionEntity toEntity(PaymentTransition transition, UUID paymentId) {
        return new PaymentTransitionEntity(transition.id(), paymentId, transition.fromState(),
            transition.toState(), transition.event(), transition.occurredAt());
    }

    public PaymentEntity toEntity(
        Payment payment,
        UUID customerId,
        UUID walletId,
        UUID serviceId,
        UUID agentId
    ) {
        return new PaymentEntity(
            payment.getId(),
            payment.getReference(),
            payment.getIdempotencyKey(),
            customerId,
            walletId,
            serviceId,
            agentId,
            payment.getAccountReference(),
            payment.getAccountFields(),
            payment.getAmount(),
            payment.getFee(),
            payment.getTotalAmount(),
            payment.getCurrentState(),
            payment.getCreatedAt(),
            payment.getCreatedAt(),
            0
        );
    }
}
