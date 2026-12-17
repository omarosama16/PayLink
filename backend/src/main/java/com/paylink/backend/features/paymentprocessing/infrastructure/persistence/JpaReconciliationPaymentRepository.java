package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import com.paylink.backend.features.paymentprocessing.application.port.ReconciliationPaymentRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaReconciliationPaymentRepository implements ReconciliationPaymentRepository {
    private final PaymentJpaRepository payments;

    public JpaReconciliationPaymentRepository(PaymentJpaRepository payments) {
        this.payments = payments;
    }

    @Override
    public Optional<PaymentSnapshot> findByReference(String reference) {
        return payments.findByReference(reference).map(this::snapshot);
    }

    @Override
    public List<PaymentSnapshot> findUnknownForSettlement(String billerCode, Instant start, Instant end) {
        return payments.findUnknownForSettlement(billerCode, start, end).stream().map(this::snapshot).toList();
    }

    private PaymentSnapshot snapshot(PaymentEntity payment) {
        return new PaymentSnapshot(payment.getId(), payment.getReference(), payment.getServiceId(),
            payment.getCurrentState(), payment.getAmount(), payment.getAccountReference());
    }
}
