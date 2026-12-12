package com.paylink.backend.features.paymentprocessing.application;

import java.math.BigDecimal;
import java.util.UUID;

public record CreatePaymentCommand(
    UUID customerId,
    UUID serviceId,
    BigDecimal amount,
    String idempotencyKey
) {}
