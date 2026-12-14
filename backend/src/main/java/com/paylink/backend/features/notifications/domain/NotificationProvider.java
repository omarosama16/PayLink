package com.paylink.backend.features.notifications.domain;

/**
 * Port implemented by infrastructure adapters for SMS, email, and push providers.
 */
public interface NotificationProvider {
    /**
     * TODO: Send the notification through the provider selected for its channel.
     * Return a rejected result for a delivery failure; do not throw provider errors
     * into payment processing.
     */
    NotificationDeliveryResult send(Notification notification);
}
