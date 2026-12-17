package com.paylink.backend.features.notifications.infrastructure.persistence;

import com.paylink.backend.features.notifications.domain.NotificationChannel;
import com.paylink.backend.features.notifications.domain.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** JPA persistence model for the notifications table; not a domain object. */
@Entity
@Table(name = "notifications")
public class NotificationEntity {
    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationChannel channel;

    @Column(nullable = false, length = 255)
    private String recipient;

    @Column(nullable = false, length = 150)
    private String template;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationStatus status;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "next_attempt_at") private Instant nextAttemptAt;
    @Column(name = "failure_reason", length = 500) private String failureReason;
    @Column(name = "provider_message_id", length = 150) private String providerMessageId;

    protected NotificationEntity() {}

    public NotificationEntity(
        UUID id,
        UUID customerId,
        UUID paymentId,
        NotificationChannel channel,
        String recipient,
        String template,
        NotificationStatus status,
        int retryCount,
        Instant createdAt
    ) {
        this(id, customerId, paymentId, channel, recipient, template, status, retryCount,
            createdAt, createdAt, null, null);
    }

    public NotificationEntity(UUID id, UUID customerId, UUID paymentId, NotificationChannel channel,
        String recipient, String template, NotificationStatus status, int retryCount, Instant createdAt,
        Instant nextAttemptAt, String failureReason, String providerMessageId) {
        this.id = id;
        this.customerId = customerId;
        this.paymentId = paymentId;
        this.channel = channel;
        this.recipient = recipient;
        this.template = template;
        this.status = status;
        this.retryCount = retryCount;
        this.createdAt = createdAt;
        this.nextAttemptAt = nextAttemptAt;
        this.failureReason = failureReason;
        this.providerMessageId = providerMessageId;
    }

    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public UUID getPaymentId() { return paymentId; }
    public NotificationChannel getChannel() { return channel; }
    public String getRecipient() { return recipient; }
    public String getTemplate() { return template; }
    public NotificationStatus getStatus() { return status; }
    public int getRetryCount() { return retryCount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public String getFailureReason() { return failureReason; }
    public String getProviderMessageId() { return providerMessageId; }
}
