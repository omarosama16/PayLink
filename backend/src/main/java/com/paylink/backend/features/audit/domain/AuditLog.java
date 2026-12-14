package com.paylink.backend.features.audit.domain;

import java.time.Instant;
import java.util.UUID;

public record AuditLog(
    UUID id,
    UUID actorId,
    String actorRole,
    String action,
    String targetEntity,
    UUID targetId,
    String reason,
    Instant createdAt
) {}
