package com.paylink.backend.features.paymentprocessing.api.dto;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.math.BigDecimal;
import java.util.List;

public record PaymentResponse(
    String reference,
    PaymentState state,
    BigDecimal amount,
    BigDecimal fee,
    BigDecimal totalAmount,
    List<PaymentTransitionResponse> history,
    String outcomeReason
) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
            payment.getReference(),
            payment.getCurrentState(),
            payment.getAmount(),
            payment.getFee(),
            payment.getTotalAmount(),
            payment.getTransitions().stream().map(PaymentTransitionResponse::from).toList(),
            payment.getOutcomeReason()
        );
    }
}
