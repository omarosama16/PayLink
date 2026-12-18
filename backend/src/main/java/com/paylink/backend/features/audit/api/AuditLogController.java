package com.paylink.backend.features.audit.api;

import com.paylink.backend.features.audit.infrastructure.persistence.AuditLogEntity;
import com.paylink.backend.features.audit.infrastructure.persistence.AuditLogJpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {
    private final AuditLogJpaRepository auditLogs;

    public AuditLogController(AuditLogJpaRepository auditLogs) {
        this.auditLogs = auditLogs;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    public List<AuditLogResponse> list(@RequestParam(required = false) UUID targetId) {
        List<AuditLogEntity> rows = targetId == null
            ? auditLogs.findTop100ByOrderByCreatedAtDesc()
            : auditLogs.findTop100ByTargetIdOrderByCreatedAtDesc(targetId);
        return rows.stream().map(AuditLogResponse::from).toList();
    }

    public record AuditLogResponse(
        UUID id,
        UUID actorId,
        String actorRole,
        String action,
        String targetEntity,
        UUID targetId,
        String reason,
        Instant createdAt
    ) {
        public static AuditLogResponse from(AuditLogEntity row) {
            return new AuditLogResponse(row.getId(), row.getActorId(), row.getActorRole(), row.getAction(),
                row.getTargetEntity(), row.getTargetId(), row.getReason(), row.getCreatedAt());
        }
    }
}
