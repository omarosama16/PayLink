package com.paylink.backend.features.paymentprocessing.api.dto;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PaymentResponse(
    UUID id,
    String reference,
    PaymentState state,
    BigDecimal amount,
    BigDecimal fee,
    BigDecimal totalAmount,
    List<PaymentTransitionResponse> history,
    String outcomeReason
) {
}
