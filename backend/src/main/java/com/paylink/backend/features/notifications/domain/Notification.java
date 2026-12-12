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
    Instant createdAt
) {
    /**
     * TODO: Create a notification in PENDING state with retryCount set to zero.
     * Require identifiers, recipient, channel, and template to be valid.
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
        throw new UnsupportedOperationException("TODO: create a pending notification");
    }

    /**
     * TODO: Return a copy in SENT state after the provider accepts delivery.
     * Do not change retryCount.
     */
    public Notification markSent() {
        throw new UnsupportedOperationException("TODO: mark notification as sent");
    }

    /**
     * TODO: Return a copy with retryCount incremented after a failed delivery.
     * Keep status PENDING while retry policy allows another attempt.
     */
    public Notification recordFailedAttempt() {
        throw new UnsupportedOperationException("TODO: record a failed delivery attempt");
    }

    /**
     * TODO: Return a copy in UNDELIVERED state after retry attempts are exhausted.
     */
    public Notification markUndelivered() {
        throw new UnsupportedOperationException("TODO: mark notification as undelivered");
    }
}
