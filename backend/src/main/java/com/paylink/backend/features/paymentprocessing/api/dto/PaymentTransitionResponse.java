package com.paylink.backend.features.paymentprocessing.api.dto;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.time.Instant;
import java.util.UUID;

public record PaymentTransitionResponse(UUID id, PaymentState fromState, PaymentState toState,
                                        String event, Instant occurredAt) {
}
