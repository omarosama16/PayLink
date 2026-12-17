package com.paylink.backend.features.refund.api.dto;

import com.paylink.backend.features.refund.domain.Refund;
import com.paylink.backend.features.refund.domain.RefundStatus;
import java.time.Instant;
import java.util.UUID;

public record RefundResponse(UUID id, UUID paymentId, UUID customerId, RefundStatus status, String reason,
                             UUID reviewedBy, Instant requestedAt, Instant reviewedAt) {
    public static RefundResponse from(Refund refund) {
        return new RefundResponse(refund.id(), refund.paymentId(), refund.customerId(), refund.status(),
            refund.reason(), refund.reviewedBy(), refund.requestedAt(), refund.reviewedAt());
    }
}
