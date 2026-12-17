package com.paylink.backend.features.refund.domain;

import java.time.Instant;
import java.util.UUID;

public record Refund(
    UUID id,
    UUID paymentId,
    UUID customerId,
    RefundStatus status,
    String reason,
    UUID reviewedBy,
    Instant requestedAt,
    Instant reviewedAt
) {
    /** Create a request for a completed payment and leave it pending support review. */
    public static Refund requested(UUID id, UUID paymentId, UUID customerId, String reason, Instant requestedAt) {
        if (id == null || paymentId == null || customerId == null) throw new IllegalArgumentException("Refund identifiers are required");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Refund reason is required");
        if (requestedAt == null) throw new IllegalArgumentException("Request time is required");
        return new Refund(id, paymentId, customerId, RefundStatus.REQUESTED, reason.trim(), null, requestedAt, null);
    }

    /** Approve only a pending request and retain the reviewer and timestamp. */
    public Refund approve(UUID supportId, Instant reviewedAt) {
        requirePending(supportId, reviewedAt);
        return new Refund(id, paymentId, customerId, RefundStatus.APPROVED, reason, supportId, requestedAt, reviewedAt);
    }

    /** Reject only a pending request and retain the reviewer and timestamp. */
    public Refund reject(UUID supportId, Instant reviewedAt) {
        requirePending(supportId, reviewedAt);
        return new Refund(id, paymentId, customerId, RefundStatus.REJECTED, reason, supportId, requestedAt, reviewedAt);
    }

    /** Mark completed after the refund and any commission reversal are committed. */
    public Refund markCompleted() {
        if (status != RefundStatus.APPROVED) throw new IllegalStateException("Only an approved refund can be completed");
        return new Refund(id, paymentId, customerId, RefundStatus.COMPLETED, reason, reviewedBy, requestedAt, reviewedAt);
    }

    private void requirePending(UUID supportId, Instant time) {
        if (status != RefundStatus.REQUESTED) throw new IllegalStateException("Refund is not awaiting review");
        if (supportId == null || time == null) throw new IllegalArgumentException("Reviewer and review time are required");
    }
}
