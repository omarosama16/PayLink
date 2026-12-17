package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import com.paylink.backend.features.paymentprocessing.application.PaymentCommissionDetails;
import com.paylink.backend.features.paymentprocessing.application.PaymentCommissionQuery;
import org.springframework.stereotype.Component;
import java.util.Optional;

@Component
public class PaymentCommissionQueryAdapter implements PaymentCommissionQuery {
    private final PaymentJpaRepository payments;
    public PaymentCommissionQueryAdapter(PaymentJpaRepository payments) { this.payments = payments; }
    @Override public Optional<PaymentCommissionDetails> findCommissionDetails(String reference) {
        return payments.findByReference(reference).map(p -> new PaymentCommissionDetails(
            p.getId(), p.getReference(), p.getCurrentState(), p.getFee(), p.getAgentId()));
    }
}
