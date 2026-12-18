package com.paylink.backend.features.audit.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

@Entity
@Table(name = "audit_logs")
@Getter
public class AuditLogEntity {
    @Id private UUID id;
    @Column(name = "actor_id", updatable = false) private UUID actorId;
    @Column(name = "actor_role", nullable = false, length = 20, updatable = false) private String actorRole;
    @Column(nullable = false, length = 100, updatable = false) private String action;
    @Column(name = "target_entity", nullable = false, length = 100, updatable = false) private String targetEntity;
    @Column(name = "target_id", updatable = false) private UUID targetId;
    @Column(nullable = false, length = 500, updatable = false) private String reason;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected AuditLogEntity() {}
    public AuditLogEntity(UUID id, UUID actorId, String actorRole, String action, String targetEntity,
                          UUID targetId, String reason, Instant createdAt) {
        this.id = id;
        this.actorId = actorId;
        this.actorRole = actorRole;
        this.action = action;
        this.targetEntity = targetEntity;
        this.targetId = targetId;
        this.reason = reason;
        this.createdAt = createdAt;
    }
}
