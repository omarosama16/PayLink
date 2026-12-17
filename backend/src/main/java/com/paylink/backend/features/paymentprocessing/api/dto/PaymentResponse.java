package com.paylink.backend.features.paymentprocessing.api.dto;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.math.BigDecimal;

public record PaymentResponse(
    String reference,
    PaymentState state,
    BigDecimal amount,
    BigDecimal fee,
    BigDecimal totalAmount
) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
            payment.getReference(),
            payment.getCurrentState(),
            payment.getAmount(),
            payment.getFee(),
            payment.getTotalAmount()
        );
    }
}
