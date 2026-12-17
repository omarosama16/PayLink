package com.paylink.backend.features.notifications.infrastructure.persistence;

import com.paylink.backend.features.notifications.domain.Notification;
import org.springframework.stereotype.Component;

/** Converts persistence records to and from the Notifications domain model. */
@Component
public class NotificationMapper {
    /** Maps the persisted record to the framework-free domain model. */
    public Notification toDomain(NotificationEntity entity) {
        return new Notification(
            entity.getId(),
            entity.getCustomerId(),
            entity.getPaymentId(),
            entity.getChannel(),
            entity.getRecipient(),
            entity.getTemplate(),
            entity.getStatus(),
            entity.getRetryCount(),
            entity.getCreatedAt(), entity.getNextAttemptAt(), entity.getFailureReason(), entity.getProviderMessageId()
        );
    }

    /** Maps the domain model to the JPA persistence record. */
    public NotificationEntity toEntity(Notification notification) {
        return new NotificationEntity(
            notification.id(),
            notification.customerId(),
            notification.paymentId(),
            notification.channel(),
            notification.recipient(),
            notification.template(),
            notification.status(),
            notification.retryCount(),
            notification.createdAt(), notification.nextAttemptAt(), notification.failureReason(), notification.providerMessageId()
        );
    }
}
