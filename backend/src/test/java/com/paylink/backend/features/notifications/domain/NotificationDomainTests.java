package com.paylink.backend.features.notifications.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationDomainTests {
    @Test
    void transitionsNotificationThroughPendingSentFailedAndUndelivered() {
        Instant now = Instant.now();
        Notification pending = Notification.pending(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            NotificationChannel.SMS, "+201000000000", "Payment completed", now);
        assertEquals(NotificationStatus.PENDING, pending.status());
        assertEquals(0, pending.retryCount());

        Notification retried = pending.recordFailedAttempt();
        assertEquals(1, retried.retryCount());
        assertEquals("Delivery failed", retried.failureReason());

        Notification undelivered = retried.markUndelivered();
        assertEquals(NotificationStatus.UNDELIVERED, undelivered.status());
        assertNull(undelivered.nextAttemptAt());
        assertThrows(IllegalStateException.class, undelivered::markSent);
        assertThrows(IllegalStateException.class, undelivered::recordFailedAttempt);
        assertThrows(IllegalStateException.class, undelivered::markUndelivered);

        Notification sent = pending.markSent("MSG-123");
        assertEquals(NotificationStatus.SENT, sent.status());
        assertEquals("MSG-123", sent.providerMessageId());
        assertNotNull(new NotificationDeliveryResult(true, "MSG-123", null));
        assertNotNull(new NotificationRecipient(pending.customerId(), "+2010", null, "token-1"));
    }

    @Test
    void validatesNotificationRetryPolicyDelays() {
        NotificationRetryPolicy policy = new NotificationRetryPolicy(3,
            List.of(Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(15)));
        assertTrue(policy.allowsRetry(1));
        assertTrue(policy.allowsRetry(3));
        assertFalse(policy.allowsRetry(4));
        assertEquals(Duration.ofMinutes(1), policy.delayBeforeRetry(0));
        assertEquals(Duration.ofMinutes(15), policy.delayBeforeRetry(2));
        assertThrows(IllegalArgumentException.class, () -> policy.delayBeforeRetry(3));
        assertThrows(IllegalArgumentException.class, () -> new NotificationRetryPolicy(-1, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new NotificationRetryPolicy(1, List.of()));
    }
}
