package com.paylink.backend.features.feeconfig.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeeConfigJpaRepository extends JpaRepository<FeeConfigEntity, UUID> {
    Optional<FeeConfigEntity> findFirstByOrderByUpdatedAtDesc();
}
