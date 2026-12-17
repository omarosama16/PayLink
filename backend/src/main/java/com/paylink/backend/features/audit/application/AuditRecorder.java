package com.paylink.backend.features.audit.application;

import com.paylink.backend.features.audit.domain.AuditLog;

public interface AuditRecorder {
    /** Persist an immutable who/when/why record in the caller's transaction. */
    AuditLog record(AuditLog auditLog);
}
