package com.paylink.backend.features.paymentprocessing.application;

import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;

public interface PaymentOrchestrator {
    Payment handlePaymentCallback(String paymentReference, PaymentState state);
    Payment handlePaymentCallback(String paymentReference, PaymentState state, String reason);
}
