package com.paylink.backend.features.paymentprocessing.domain;

public interface PaymentStateHandler {
    PaymentTransition holdFunds(Payment payment);
    PaymentTransition sendToBiller(Payment payment);
    PaymentTransition confirm(Payment payment);
    PaymentTransition fail(Payment payment);
    default PaymentTransition fail(Payment payment, String reason) { return fail(payment); }
    PaymentTransition markUnknown(Payment payment);
    PaymentTransition reject(Payment payment);
    default PaymentTransition reject(Payment payment, String reason) { return reject(payment); }
    PaymentTransition refund(Payment payment);
}
