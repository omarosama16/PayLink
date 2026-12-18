package com.paylink.backend.features.paymentprocessing.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.Map;

public record CreatePaymentRequest(
    @NotNull UUID customerId,
    @NotNull UUID serviceId,
    @NotNull @DecimalMin("0.01") BigDecimal amount,
    @NotBlank String idempotencyKey,
    @NotBlank String accountReference,
    Map<String, String> fields,
    String agentTerminalId,
    UUID billInquiryId
) {}
