package com.paylink.backend.features.notifications.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * One delivery attempt for one customer, payment, and notification channel.
 *
 * A payment outcome should create separate notification records for SMS and PUSH.
 */
public record Notification(
    UUID id,
    UUID customerId,
    UUID paymentId,
    NotificationChannel channel,
    String recipient,
    String template,
    NotificationStatus status,
    int retryCount,
    Instant createdAt,
    Instant nextAttemptAt,
    String failureReason,
    String providerMessageId
) {
    /**
     * Create a PENDING notification with no failed delivery attempts.
     * Identifiers, recipient, channel, and template must be valid.
     */
    public static Notification pending(
        UUID id,
        UUID customerId,
        UUID paymentId,
        NotificationChannel channel,
        String recipient,
        String template,
        Instant createdAt
    ) {
        if (id == null || customerId == null || paymentId == null || channel == null || createdAt == null)
            throw new IllegalArgumentException("Notification identifiers, channel, and time are required");
        if (recipient == null || recipient.isBlank() || template == null || template.isBlank())
            throw new IllegalArgumentException("Notification recipient and template are required");
        return new Notification(id, customerId, paymentId, channel, recipient.trim(), template.trim(),
            NotificationStatus.PENDING, 0, createdAt, createdAt, null, null);
    }

    public Notification(UUID id, UUID customerId, UUID paymentId, NotificationChannel channel, String recipient,
                        String template, NotificationStatus status, int retryCount, Instant createdAt) {
        this(id, customerId, paymentId, channel, recipient, template, status, retryCount, createdAt, createdAt, null, null);
    }

    /**
     * Return a copy in SENT state after the provider accepts delivery.
     * The retry count is unchanged.
     */
    public Notification markSent() {
        return markSent(null);
    }

    public Notification markSent(String messageId) {
        if (status != NotificationStatus.PENDING) throw new IllegalStateException("Only pending notifications can be sent");
        return new Notification(id, customerId, paymentId, channel, recipient, template,
            NotificationStatus.SENT, retryCount, createdAt, null, null, messageId);
    }

    /**
     * Return a copy with retryCount incremented after a failed delivery.
     * The notification remains PENDING until retries are exhausted.
     */
    public Notification recordFailedAttempt() {
        return failedAttempt(Instant.now(), "Delivery failed");
    }

    public Notification failedAttempt(Instant nextAttemptAt, String reason) {
        if (status != NotificationStatus.PENDING) throw new IllegalStateException("Only pending notifications can be retried");
        if (reason == null || reason.isBlank()) reason = "Delivery failed";
        return new Notification(id, customerId, paymentId, channel, recipient, template,
            NotificationStatus.PENDING, retryCount + 1, createdAt, nextAttemptAt, reason.trim(), providerMessageId);
    }

    /**
     * Return a copy in UNDELIVERED state after retry attempts are exhausted.
     */
    public Notification markUndelivered() {
        if (status != NotificationStatus.PENDING) throw new IllegalStateException("Only pending notifications can be marked undelivered");
        return new Notification(id, customerId, paymentId, channel, recipient, template,
            NotificationStatus.UNDELIVERED, retryCount, createdAt, null, failureReason, providerMessageId);
    }
}
