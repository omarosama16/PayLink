package com.paylink.backend.features.notifications.application;

import com.paylink.backend.features.notifications.domain.Notification;
import com.paylink.backend.features.notifications.domain.NotificationChannel;
import com.paylink.backend.features.notifications.domain.NotificationDeliveryResult;
import com.paylink.backend.features.notifications.domain.NotificationProvider;
import com.paylink.backend.features.notifications.domain.NotificationRecipient;
import com.paylink.backend.features.notifications.domain.NotificationRepository;
import com.paylink.backend.features.notifications.domain.NotificationRetryPolicy;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

@Service
public class NotificationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository notifications;
    private final NotificationProvider provider;
    private final NotificationRecipientResolver recipients;
    private final NotificationRetryPolicy policy;

    public NotificationService(NotificationRepository notifications, NotificationProvider provider,
        NotificationRecipientResolver recipients, NotificationRetryPolicy policy) {
        this.notifications = notifications; this.provider = provider; this.recipients = recipients;
        this.policy = policy;
    }

    public void notifyPaymentCompleted(Payment payment) {
        createDeliveries(payment, "Payment completed", "Your payment " + payment.getReference() + " completed successfully.");
    }

    public void notifyPaymentFailed(Payment payment) {
        String reason = payment.getOutcomeReason() == null ? "The biller could not complete the payment." : payment.getOutcomeReason();
        createDeliveries(payment, "Payment failed", "Your payment " + payment.getReference() + " failed: " + reason);
    }

    @Transactional
    public void retryNotification(Notification notification, int attemptsMade, NotificationRetryPolicy retryPolicy) {
        if (notification == null || retryPolicy == null) throw new IllegalArgumentException("Notification and retry policy are required");
        Notification current = notifications.findById(notification.id()).orElse(null);
        if (current == null || current.status() != com.paylink.backend.features.notifications.domain.NotificationStatus.PENDING
            || current.retryCount() != attemptsMade) return;
        deliver(current, retryPolicy);
    }

    public void retryById(UUID notificationId) {
        notifications.findById(notificationId).ifPresent(notification -> retryNotification(notification, notification.retryCount(), policy));
    }

    @Scheduled(fixedDelayString = "${paylink.notifications.poll-interval-ms:1000}")
    public void retryDueNotifications() {
        for (Notification notification : notifications.findPendingForRetry())
            retryNotification(notification, notification.retryCount(), policy);
    }

    @Transactional
    public Notification deliver(Notification notification) { return deliver(notification, policy); }

    @Transactional
    protected Notification deliver(Notification notification, NotificationRetryPolicy retryPolicy) {
        if (notification.status() != com.paylink.backend.features.notifications.domain.NotificationStatus.PENDING)
            return notification;
        NotificationDeliveryResult result;
        try { result = provider.send(notification); }
        catch (RuntimeException failure) {
            LOGGER.warn("Notification provider failed for {}: {}", notification.id(), failure.getMessage());
            result = new NotificationDeliveryResult(false, null, "Notification provider is unavailable");
        }
        if (result != null && result.accepted()) return notifications.save(notification.markSent(result.providerMessageId()));

        String reason = result == null || result.failureReason() == null ? "Notification provider rejected delivery" : result.failureReason();
        Notification failed = notification.failedAttempt(null, reason);
        if (!retryPolicy.allowsRetry(failed.retryCount()))
            return notifications.save(failed.markUndelivered());
        Instant retryAt = Instant.now().plus(retryPolicy.delayBeforeRetry(notification.retryCount()));
        Notification pending = notification.failedAttempt(retryAt, reason);
        return notifications.save(pending);
    }

    @Transactional
    protected void createDeliveries(Payment payment, String title, String message) {
        if (payment == null) return;
        NotificationRecipient recipient = recipients.resolve(payment);
        if (recipient == null || recipient.customerId() == null) return;
        for (NotificationChannel channel : List.of(NotificationChannel.SMS, NotificationChannel.PUSH)) {
            String destination = channel == NotificationChannel.SMS ? recipient.phoneNumber() : recipient.pushToken();
            if (destination == null || destination.isBlank()) {
                LOGGER.warn("No {} destination is available for customer {}", channel, recipient.customerId());
                continue;
            }
            String template = (title + ": " + message).substring(0, Math.min(145, (title + ": " + message).length()));
            // A failed transaction can be retried by the event listener; avoid duplicate receipts.
            if (notifications.existsForPayment(payment.getId(), channel, template)) continue;
            Notification pending = Notification.pending(UUID.randomUUID(), recipient.customerId(), payment.getId(),
                channel, destination, template, Instant.now());
            deliver(notifications.save(pending));
        }
    }
}
