package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentJpaRepository extends JpaRepository<PaymentEntity, UUID> {
    Optional<PaymentEntity> findByReference(String reference);
    Optional<PaymentEntity> findByIdempotencyKey(String idempotencyKey);
}
