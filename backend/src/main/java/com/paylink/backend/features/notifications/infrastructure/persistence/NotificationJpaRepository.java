package com.paylink.backend.features.notifications.infrastructure.persistence;

import com.paylink.backend.features.notifications.domain.NotificationStatus;
import com.paylink.backend.features.notifications.domain.NotificationChannel;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to notification persistence records. */
public interface NotificationJpaRepository
    extends JpaRepository<NotificationEntity, UUID> {
    /** Spring Data derives this query from the method name. */
    List<NotificationEntity> findAllByStatus(NotificationStatus status);

    /** Spring Data derives this query from the method name. */
    List<NotificationEntity> findAllByPaymentId(UUID paymentId);
    List<NotificationEntity> findAllByStatusAndNextAttemptAtLessThanEqual(NotificationStatus status, java.time.Instant now);
    boolean existsByPaymentIdAndChannelAndTemplate(UUID paymentId, NotificationChannel channel, String template);
}
