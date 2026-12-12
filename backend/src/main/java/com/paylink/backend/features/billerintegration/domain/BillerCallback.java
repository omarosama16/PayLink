package com.paylink.backend.features.billerintegration.domain;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.time.Instant;

public record BillerCallback(
    String paymentReference,
    PaymentState state,
    Instant occurredAt
) {}
