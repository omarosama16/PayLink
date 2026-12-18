package com.paylink.backend.features.audit.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogJpaRepository extends JpaRepository<AuditLogEntity, UUID> {
    List<AuditLogEntity> findTop100ByOrderByCreatedAtDesc();
    List<AuditLogEntity> findTop100ByTargetIdOrderByCreatedAtDesc(UUID targetId);
}
