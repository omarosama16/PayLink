package com.paylink.backend.features.notifications.domain;

/**
 * Port implemented by infrastructure adapters for SMS, email, and push providers.
 */
public interface NotificationProvider {
    /**
     * Send through the provider selected for the notification channel.
     * Report delivery failures as rejected results so they cannot affect payment processing.
     */
    NotificationDeliveryResult send(Notification notification);
}
