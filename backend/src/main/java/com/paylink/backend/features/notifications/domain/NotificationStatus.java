package com.paylink.backend.features.notifications.domain;

/**
 * Notification delivery lifecycle. Failed attempts remain PENDING while retries
 * remain; exhausted notifications become UNDELIVERED.
 */
public enum NotificationStatus {
    PENDING,
    SENT,
    UNDELIVERED
}
