package com.paylink.backend.features.refund.infrastructure.persistence;

import com.paylink.backend.features.refund.domain.RefundStatus;
import com.paylink.backend.features.refund.domain.Refund;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refunds")
public class RefundEntity {
    @Id private UUID id;
    @Column(name = "payment_id", nullable = false) private UUID paymentId;
    @Column(name = "customer_id", nullable = false) private UUID customerId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private RefundStatus status;
    @Column(nullable = false, length = 500) private String reason;
    @Column(name = "reviewed_by") private UUID reviewedBy;
    @Column(name = "requested_at", nullable = false) private Instant requestedAt;
    @Column(name = "reviewed_at") private Instant reviewedAt;

    protected RefundEntity() {}
    public RefundEntity(UUID id, UUID paymentId, UUID customerId, RefundStatus status, String reason,
                        UUID reviewedBy, Instant requestedAt, Instant reviewedAt) {
        this.id = id;
        this.paymentId = paymentId;
        this.customerId = customerId;
        this.status = status;
        this.reason = reason;
        this.reviewedBy = reviewedBy;
        this.requestedAt = requestedAt;
        this.reviewedAt = reviewedAt;
    }
    public UUID getId() { return id; }
    public UUID getPaymentId() { return paymentId; }
    public UUID getCustomerId() { return customerId; }
    public RefundStatus getStatus() { return status; }
    public String getReason() { return reason; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getReviewedAt() { return reviewedAt; }
    public void update(Refund refund) {
        status = refund.status();
        reviewedBy = refund.reviewedBy();
        reviewedAt = refund.reviewedAt();
    }
}
