package com.paylink.backend.features.notifications.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistence port owned by the Notifications feature. */
public interface NotificationRepository {
    /** TODO: Load a notification by its identifier. */
    Optional<Notification> findById(UUID notificationId);

    /** TODO: Persist a notification and return its saved representation. */
    Notification save(Notification notification);

    /** TODO: Find pending notifications eligible for retry processing. */
    List<Notification> findPendingForRetry();

    boolean existsForPayment(UUID paymentId, NotificationChannel channel, String template);
}
