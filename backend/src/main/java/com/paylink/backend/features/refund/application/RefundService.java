package com.paylink.backend.features.refund.application;

import com.paylink.backend.features.refund.domain.Refund;
import java.util.UUID;

public interface RefundService {
    /** TODO: Verify ownership and Completed payment status, then create a support-review request. */
    Refund request(UUID paymentId, UUID customerId, String reason);

    /** TODO: Approve once and atomically refund the full amount and reverse any agent commission. */
    Refund approve(UUID refundId, UUID supportId);

    /** TODO: Reject a pending request and persist the support decision. */
    Refund reject(UUID refundId, UUID supportId);

    /** TODO: Load a refund request or raise the standard not-found exception. */
    Refund getRefund(UUID refundId);
}
