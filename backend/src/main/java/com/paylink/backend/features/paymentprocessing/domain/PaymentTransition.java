package com.paylink.backend.features.paymentprocessing.domain;

import java.time.Instant;
import java.util.UUID;

public record PaymentTransition(
    UUID id,
    PaymentState fromState,
    PaymentState toState,
    String event,
    Instant occurredAt
) {}
