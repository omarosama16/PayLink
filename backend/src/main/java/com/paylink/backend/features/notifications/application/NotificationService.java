package com.paylink.backend.features.notifications.application;

import com.paylink.backend.features.notifications.domain.Notification;
import com.paylink.backend.features.notifications.domain.NotificationProvider;
import com.paylink.backend.features.notifications.domain.NotificationRepository;
import com.paylink.backend.features.notifications.domain.NotificationRetryPolicy;
import com.paylink.backend.features.paymentprocessing.domain.Payment;

/**
 * Application use cases for creating, delivering, and retrying notifications.
 */
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final NotificationProvider notificationProvider;
    private final NotificationRecipientResolver recipientResolver;

    /** TODO: Inject the repository, channel provider, and customer recipient resolver. */
    public NotificationService(
        NotificationRepository notificationRepository,
        NotificationProvider notificationProvider,
        NotificationRecipientResolver recipientResolver
    ) {
        this.notificationRepository = notificationRepository;
        this.notificationProvider = notificationProvider;
        this.recipientResolver = recipientResolver;
    }

    /**
     * TODO: Resolve the recipient and create separate SMS and PUSH notifications
     * for the completed payment. Persist them and dispatch delivery asynchronously.
     * Notification failure must never change the payment state.
     */
    public void notifyPaymentCompleted(Payment payment) {
        throw new UnsupportedOperationException("TODO: notify customer of completed payment");
    }

    /**
     * TODO: Resolve the recipient and create separate SMS and PUSH notifications
     * for the failed payment, including its clear failure reason.
     * The failure reason must be added to the payment event contract before this is
     * wired to the payment module.
     */
    public void notifyPaymentFailed(Payment payment) {
        throw new UnsupportedOperationException("TODO: notify customer of failed payment");
    }

    /**
     * TODO: Load the pending notification, send through the provider, persist SENT
     * on acceptance, or increment retry count and schedule another attempt. After
     * the configured retry limit, persist UNDELIVERED.
     */
    public void retryNotification(
        Notification notification,
        int attemptsMade,
        NotificationRetryPolicy retryPolicy
    ) {
        throw new UnsupportedOperationException("TODO: execute notification delivery/retry");
    }

    /**
     * TODO: Send a pending notification once and persist the outcome. Return the
     * updated notification so retry scheduling can use its state and count.
     */
    public Notification deliver(Notification notification) {
        throw new UnsupportedOperationException("TODO: deliver one notification");
    }
}
