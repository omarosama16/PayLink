package com.paylink.backend.features.notifications.application;

import com.paylink.backend.features.notifications.domain.Notification;
import com.paylink.backend.features.notifications.domain.NotificationRetryPolicy;
import java.util.UUID;

/** Command that asks the notification use case to retry one persisted delivery. */
public class NotificationRetryCommand {
    private final UUID notificationId;
    private final int attemptsMade;
    private final NotificationRetryPolicy policy;
    private final NotificationService notificationService;

    /** TODO: Inject the application service and immutable retry configuration. */
    public NotificationRetryCommand(
        UUID notificationId,
        int attemptsMade,
        NotificationRetryPolicy policy,
        NotificationService notificationService
    ) {
        this.notificationId = notificationId;
        this.attemptsMade = attemptsMade;
        this.policy = policy;
        this.notificationService = notificationService;
    }

    /**
     * TODO: Execute exactly one retry attempt for the supplied notification.
     * Ensure duplicate scheduled commands do not produce duplicate delivery.
     */
    public void execute(Notification notification) {
        if (!notificationId.equals(notification.id())) {
            throw new IllegalArgumentException("Notification ID does not match retry command");
        }
        notificationService.retryNotification(notification, attemptsMade, policy);
    }
}
