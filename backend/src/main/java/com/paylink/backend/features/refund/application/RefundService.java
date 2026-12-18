package com.paylink.backend.features.refund.application;

import com.paylink.backend.features.refund.domain.Refund;
import com.paylink.backend.features.refund.domain.RefundStatus;
import java.util.List;
import java.util.UUID;

public interface RefundService {
    /** Verify ownership and completed payment status, then request support review. */
    Refund request(UUID paymentId, UUID customerId, String reason);

    /** Approve once and atomically refund the total and reverse any agent commission. */
    Refund approve(UUID refundId, UUID supportId, String actorRole);

    /** Reject a pending request and persist the support decision. */
    Refund reject(UUID refundId, UUID supportId, String actorRole);

    default Refund reject(UUID refundId, UUID supportId, String actorRole, String reason) {
        return reject(refundId, supportId, actorRole);
    }

    /** Load a refund request or raise the standard not-found exception. */
    Refund getRefund(UUID refundId);

    /** List refund requests (optionally filtered by status) for support review. */
    default List<Refund> listRefunds(RefundStatus status) { return List.of(); }
    default List<Refund> listForCustomer(UUID customerId) { return List.of(); }
}
