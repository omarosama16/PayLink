package com.paylink.backend.features.audit.application;

import com.paylink.backend.features.audit.domain.AuditLog;

public interface AuditRecorder {
    /** TODO: Persist an immutable who/when/why record in the same transaction as the money or admin change. */
    AuditLog record(AuditLog auditLog);
}
