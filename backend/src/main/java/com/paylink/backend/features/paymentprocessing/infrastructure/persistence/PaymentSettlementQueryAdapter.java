package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import com.paylink.backend.features.paymentprocessing.application.PaymentSettlementQuery;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class PaymentSettlementQueryAdapter implements PaymentSettlementQuery {
    private final PaymentJpaRepository payments;
    private final PaymentMapper mapper;
    public PaymentSettlementQueryAdapter(PaymentJpaRepository payments, PaymentMapper mapper) {
        this.payments = payments; this.mapper = mapper;
    }
    @Override public List<Payment> findPaymentsForSettlement(String billerCode) {
        // The payment schema stores service_id; biller ownership is resolved through the service relation.
        return payments.findAllByBillerCode(billerCode).stream().map(mapper::toDomain).toList();
    }
}
