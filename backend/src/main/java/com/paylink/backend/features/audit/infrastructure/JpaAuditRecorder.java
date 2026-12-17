package com.paylink.backend.features.audit.infrastructure;

import com.paylink.backend.features.audit.application.AuditRecorder;
import com.paylink.backend.features.audit.domain.AuditLog;
import com.paylink.backend.features.audit.infrastructure.persistence.AuditLogEntity;
import com.paylink.backend.features.audit.infrastructure.persistence.AuditLogJpaRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JpaAuditRecorder implements AuditRecorder {
    private final AuditLogJpaRepository repository;

    public JpaAuditRecorder(AuditLogJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public AuditLog record(AuditLog auditLog) {
        if (auditLog == null || blank(auditLog.actorRole()) || blank(auditLog.action())
            || blank(auditLog.targetEntity()) || blank(auditLog.reason())) {
            throw new IllegalArgumentException("Audit actor role, action, target, and reason are required");
        }
        AuditLog saved = new AuditLog(
            auditLog.id() == null ? UUID.randomUUID() : auditLog.id(), auditLog.actorId(),
            auditLog.actorRole(), auditLog.action(), auditLog.targetEntity(), auditLog.targetId(),
            auditLog.reason(), auditLog.createdAt() == null ? Instant.now() : auditLog.createdAt()
        );
        repository.save(new AuditLogEntity(saved.id(), saved.actorId(), saved.actorRole(), saved.action(),
            saved.targetEntity(), saved.targetId(), saved.reason(), saved.createdAt()));
        return saved;
    }

    private boolean blank(String value) { return value == null || value.isBlank(); }
}
