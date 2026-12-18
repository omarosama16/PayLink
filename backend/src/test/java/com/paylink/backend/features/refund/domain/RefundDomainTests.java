package com.paylink.backend.features.refund.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefundDomainTests {
    @Test
    void enforcesRefundApprovalRejectionAndCompletionLifecycle() {
        UUID supportId = UUID.randomUUID();
        Instant now = Instant.now();

        Refund requested = Refund.requested(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Charged twice", now);
        assertEquals(RefundStatus.REQUESTED, requested.status());

        Refund approved = requested.approve(supportId, now.plusSeconds(10));
        assertEquals(RefundStatus.APPROVED, approved.status());
        assertEquals(supportId, approved.reviewedBy());
        assertThrows(IllegalStateException.class, () -> approved.reject(supportId, now));

        Refund completed = approved.markCompleted();
        assertEquals(RefundStatus.COMPLETED, completed.status());
        assertThrows(IllegalStateException.class, completed::markCompleted);

        Refund forRejection = Refund.requested(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Wrong meter", now);
        Refund rejected = forRejection.reject(supportId, now.plusSeconds(5));
        assertEquals(RefundStatus.REJECTED, rejected.status());
        assertThrows(IllegalStateException.class, () -> rejected.approve(supportId, now));
        assertThrows(IllegalStateException.class, rejected::markCompleted);

        assertThrows(IllegalArgumentException.class,
            () -> Refund.requested(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), " ", now));
    }
}
