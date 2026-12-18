package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentTransitionJpaRepository
    extends JpaRepository<PaymentTransitionEntity, UUID> {
    List<PaymentTransitionEntity> findAllByPaymentIdOrderByOccurredAtDesc(UUID paymentId);
}
