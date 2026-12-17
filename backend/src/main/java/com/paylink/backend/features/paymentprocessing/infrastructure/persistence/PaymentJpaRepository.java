package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PaymentJpaRepository extends JpaRepository<PaymentEntity, UUID> {
    Optional<PaymentEntity> findByReference(String reference);
    Optional<PaymentEntity> findByIdempotencyKey(String idempotencyKey);

    @Query(value = "select p.* from payments p join services s on s.id = p.service_id join billers b on b.id = s.biller_id where upper(b.code) = upper(:billerCode)", nativeQuery = true)
    List<PaymentEntity> findAllByBillerCode(@Param("billerCode") String billerCode);
}
