package com.paylink.backend.features.refund.application;

import com.paylink.backend.features.refund.domain.Refund;
import java.util.UUID;

public interface RefundService {
    /** Verify ownership and completed payment status, then request support review. */
    Refund request(UUID paymentId, UUID customerId, String reason);

    /** Approve once and atomically refund the total and reverse any agent commission. */
    Refund approve(UUID refundId, UUID supportId, String actorRole);

    /** Reject a pending request and persist the support decision. */
    Refund reject(UUID refundId, UUID supportId, String actorRole);

    /** Load a refund request or raise the standard not-found exception. */
    Refund getRefund(UUID refundId);
}
