package com.paylink.backend.features.paymentprocessing.api.dto;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.paymentprocessing.domain.PaymentTransition;
import java.time.Instant;
import java.util.UUID;

public record PaymentTransitionResponse(UUID id, PaymentState fromState, PaymentState toState,
                                        String event, Instant occurredAt) {
    public static PaymentTransitionResponse from(PaymentTransition transition) {
        return new PaymentTransitionResponse(transition.id(), transition.fromState(), transition.toState(),
            transition.event(), transition.occurredAt());
    }
}
