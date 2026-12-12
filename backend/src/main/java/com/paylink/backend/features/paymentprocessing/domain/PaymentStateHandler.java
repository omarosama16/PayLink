package com.paylink.backend.features.paymentprocessing.domain;

public interface PaymentStateHandler {
    PaymentTransition holdFunds(Payment payment);
    PaymentTransition sendToBiller(Payment payment);
    PaymentTransition confirm(Payment payment);
    PaymentTransition fail(Payment payment);
    PaymentTransition markUnknown(Payment payment);
    PaymentTransition reject(Payment payment);
    PaymentTransition refund(Payment payment);
}
