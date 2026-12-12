package com.paylink.backend.features.notifications.domain;

/** Channels required or allowed for customer notification delivery. */
public enum NotificationChannel {
    /** Required on payment completion and failure. */
    SMS,
    /** Supported channel; delivery policy is configured separately. */
    EMAIL,
    /** Required on payment completion and failure. */
    PUSH
}
