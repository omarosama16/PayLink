package com.paylink.backend.features.paymentprocessing.application;

import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;

public interface PaymentOrchestrator {
    Payment initiatePayment(Customer customer, BillerService service,
                             java.math.BigDecimal amount, String idempotencyKey);
    Payment processPayment(Payment payment);
    Payment handlePaymentCallback(String paymentReference, PaymentState state);
}
