package com.paylink.backend.features.notifications.application;

import com.paylink.backend.features.notifications.domain.PaymentEventListener;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Profile("!rabbitmq")
public class NotificationEventListener implements PaymentEventListener {
    private final NotificationService notifications;

    public NotificationEventListener(NotificationService notifications) { this.notifications = notifications; }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOutcome(PaymentOutcomeEvent event) {
        if (event.completed()) notifications.notifyPaymentCompleted(event.payment());
        else notifications.notifyPaymentFailed(event.payment());
    }

    @Override public void onPaymentCompleted(Payment payment) { notifications.notifyPaymentCompleted(payment); }
    @Override public void onPaymentFailed(Payment payment) { notifications.notifyPaymentFailed(payment); }
}
