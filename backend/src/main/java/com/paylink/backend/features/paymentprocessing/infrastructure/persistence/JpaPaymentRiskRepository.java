package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import com.paylink.backend.features.paymentprocessing.application.port.PaymentRiskRepository;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaPaymentRiskRepository implements PaymentRiskRepository {
    private final PaymentJpaRepository payments;

    public JpaPaymentRiskRepository(PaymentJpaRepository payments) {
        this.payments = payments;
    }

    @Override
    public BigDecimal sumEligibleDailyAmount(UUID customerId, Instant start, Instant end) {
        return payments.sumEligibleDailyAmount(customerId, start, end);
    }

    @Override
    public long countAttempts(UUID customerId, Instant start, Instant end) {
        return payments.countByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(customerId, start, end);
    }

    @Override
    public List<UnknownPayment> findOldestUnknownPayments(int limit) {
        if (limit < 1) return List.of();
        return payments.findTop100ByCurrentStateOrderByCreatedAtAsc(PaymentState.Unknown).stream()
            .limit(limit).map(payment -> new UnknownPayment(payment.getReference(), payment.getServiceId())).toList();
    }
}
