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
    /** TODO: Create a request only for a Completed payment and leave it pending support review. */
    public static Refund requested(UUID id, UUID paymentId, UUID customerId, String reason, Instant requestedAt) {
        throw new UnsupportedOperationException("TODO: request refund");
    }

    /** TODO: Approve only a pending request and retain the reviewing support actor and timestamp. */
    public Refund approve(UUID supportId, Instant reviewedAt) {
        throw new UnsupportedOperationException("TODO: approve refund");
    }

    /** TODO: Reject only a pending request and retain the reviewing support actor and timestamp. */
    public Refund reject(UUID supportId, Instant reviewedAt) {
        throw new UnsupportedOperationException("TODO: reject refund");
    }

    /** TODO: Mark completed only after the full refund and commission reversal ledger entries are committed. */
    public Refund markCompleted() {
        throw new UnsupportedOperationException("TODO: complete refund");
    }
}
