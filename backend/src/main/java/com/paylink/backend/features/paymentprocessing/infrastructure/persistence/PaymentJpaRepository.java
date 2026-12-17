package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface PaymentJpaRepository extends JpaRepository<PaymentEntity, UUID> {
    List<PaymentEntity> findTop100ByCurrentStateOrderByCreatedAtAsc(com.paylink.backend.features.paymentprocessing.domain.PaymentState state);
    Optional<PaymentEntity> findByReference(String reference);
    Optional<PaymentEntity> findByIdempotencyKey(String idempotencyKey);
    long countByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(UUID customerId, Instant start, Instant end);
    @Query(value = "select coalesce(sum(amount), 0) from payments where customer_id = :customerId " +
        "and created_at >= :start and created_at < :end and current_state not in ('Failed', 'Refunded', 'Rejected')",
        nativeQuery = true)
    BigDecimal sumEligibleDailyAmount(@Param("customerId") UUID customerId, @Param("start") Instant start,
                                      @Param("end") Instant end);
    @Query(value = "select p.* from payments p join services s on s.id = p.service_id " +
        "join billers b on b.id = s.biller_id where b.code = :billerCode and p.current_state = 'Unknown' " +
        "and p.created_at >= :start and p.created_at < :end", nativeQuery = true)
    List<PaymentEntity> findUnknownForSettlement(@Param("billerCode") String billerCode,
        @Param("start") Instant start, @Param("end") Instant end);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PaymentEntity p where p.reference = :reference")
    Optional<PaymentEntity> findByReferenceForUpdate(@Param("reference") String reference);
}
