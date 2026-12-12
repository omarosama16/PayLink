package com.paylink.backend.features.notifications.application;

import com.paylink.backend.features.notifications.domain.PaymentEventListener;
import com.paylink.backend.features.paymentprocessing.domain.Payment;

/** Concrete Observer that forwards payment outcomes to notification use cases. */
public class NotificationEventListener implements PaymentEventListener {
    private final NotificationService notificationService;

    /** TODO: Inject the application service or an asynchronous event publisher. */
    public NotificationEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * TODO: Publish the completion event asynchronously after the payment
     * transaction commits. Provider failures must not propagate into payment flow.
     */
    @Override
    public void onPaymentCompleted(Payment payment) {
        notificationService.notifyPaymentCompleted(payment);
    }

    /**
     * TODO: Publish the failure event asynchronously after payment and wallet
     * release commit. Include a clear failure reason; the current Payment contract
     * does not yet expose one.
     */
    @Override
    public void onPaymentFailed(Payment payment) {
        notificationService.notifyPaymentFailed(payment);
    }
}
