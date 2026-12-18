package com.paylink.backend.features.refund.infrastructure.persistence;

import com.paylink.backend.features.refund.domain.RefundStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefundJpaRepository extends JpaRepository<RefundEntity, UUID> {
    boolean existsByPaymentId(UUID paymentId);
    List<RefundEntity> findAllByOrderByRequestedAtDesc();
    List<RefundEntity> findTop50ByCustomerIdOrderByRequestedAtDesc(UUID customerId);
    List<RefundEntity> findAllByStatusOrderByRequestedAtDesc(RefundStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RefundEntity r where r.id = :id")
    Optional<RefundEntity> findByIdForUpdate(@Param("id") UUID id);
}
