package com.paylink.backend.features.billerintegration.domain;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;

public record BillerPaymentResult(
    String billerReference,
    PaymentState state,
    String message
) {}
