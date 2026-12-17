package com.paylink.backend.features.paymentprocessing.application;

import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.shared.exception.FeatureNotImplementedException;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;

@Service
public class PaymentService implements PaymentOrchestrator {
    /** TODO: Enforce idempotency, validate customer/service, calculate fees, and persist the initial state. */
    public Payment createPayment(CreatePaymentCommand command) {
        throw new FeatureNotImplementedException("Payment creation");
    }

    /** TODO: Load the payment and transition history by its public reference or raise not-found. */
    public Payment getPayment(String reference) {
        throw new FeatureNotImplementedException("Payment lookup");
    }

    /** TODO: Validate eligibility and create a payment with an immutable request identity. */
    @Override
    public Payment initiatePayment(
        Customer customer,
        BillerService service,
        BigDecimal amount,
        String idempotencyKey
    ) {
        throw new FeatureNotImplementedException("Payment initiation");
    }

    /** TODO: Run fraud checks, hold funds, call the biller with a timeout, and map outcomes safely. */
    @Override
    public Payment processPayment(Payment payment) {
        throw new FeatureNotImplementedException("Payment processing");
    }

    /** TODO: Apply callback idempotently and capture or release the corresponding wallet hold. */
    @Override
    public Payment handlePaymentCallback(String paymentReference, PaymentState state) {
        throw new FeatureNotImplementedException("Payment callbacks");
    }
}
