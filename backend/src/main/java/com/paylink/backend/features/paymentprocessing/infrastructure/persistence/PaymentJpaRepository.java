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
    List<PaymentEntity> findTop50ByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    List<PaymentEntity> findTop50ByAgentIdOrderByCreatedAtDesc(UUID agentId);
    List<PaymentEntity> findTop50ByOrderByCreatedAtDesc();
    List<PaymentEntity> findTop100ByCurrentStateOrderByCreatedAtAsc(com.paylink.backend.features.paymentprocessing.domain.PaymentState state);
    Optional<PaymentEntity> findByReference(String reference);
    Optional<PaymentEntity> findByIdempotencyKey(String idempotencyKey);
    long countByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(UUID customerId, Instant start, Instant end);
    @Query("select p from PaymentEntity p where p.currentState = 'Unknown' " +
        "and p.retryCount < :maxAttempts and (p.nextRetryAt is null or p.nextRetryAt <= :now) " +
        "order by p.createdAt asc")
    List<PaymentEntity> findDueUnknownPayments(@Param("maxAttempts") int maxAttempts, @Param("now") Instant now);
    @Query(value = "select coalesce(sum(p.amount), 0) from payments p " +
        "left join refunds r on r.payment_id = p.id and r.status = 'COMPLETED' " +
        "where p.customer_id = :customerId " +
        "and p.created_at >= :start and p.created_at < :end " +
        "and p.current_state not in ('Initiated', 'Failed', 'Refunded', 'Rejected') " +
        "and r.id is null",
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
