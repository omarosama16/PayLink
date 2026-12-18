package com.paylink.backend.features.billinquiry.infrastructure.persistence;

import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillInquiryJpaRepository extends JpaRepository<BillInquiryEntity, UUID> {
    Page<BillInquiryEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select inquiry from BillInquiryEntity inquiry where inquiry.id = :id")
    java.util.Optional<BillInquiryEntity> findByIdForUpdate(@Param("id") UUID id);
}
