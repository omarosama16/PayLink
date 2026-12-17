package com.paylink.backend.features.paymentprocessing.application;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.Map;

public record CreatePaymentCommand(
    UUID customerId,
    UUID serviceId,
    BigDecimal amount,
    String idempotencyKey,
    String accountReference,
    Map<String, String> fields,
    String agentTerminalId
) {
    public CreatePaymentCommand(UUID customerId, UUID serviceId, BigDecimal amount, String idempotencyKey) {
        this(customerId, serviceId, amount, idempotencyKey, null, Map.of(), null);
    }
    public CreatePaymentCommand { fields = fields == null ? Map.of() : Map.copyOf(fields); }
}
