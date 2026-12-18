package com.paylink.backend.features.paymentprocessing.application;

import java.time.Instant;

public record PaymentOutcomeMessage(
    String paymentReference,
    String paymentState,
    String reason,
    Instant occurredAt
) {}
