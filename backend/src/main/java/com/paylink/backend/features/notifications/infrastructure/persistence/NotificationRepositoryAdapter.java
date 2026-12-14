package com.paylink.backend.features.notifications.infrastructure.persistence;

import com.paylink.backend.features.notifications.domain.Notification;
import com.paylink.backend.features.notifications.domain.NotificationRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Infrastructure adapter that implements the domain notification repository port. */
@Repository
public class NotificationRepositoryAdapter implements NotificationRepository {
    private final NotificationJpaRepository jpaRepository;
    private final NotificationMapper mapper;

    public NotificationRepositoryAdapter(
        NotificationJpaRepository jpaRepository,
        NotificationMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    /** TODO: Load the persistence record and map it to the domain model. */
    @Override
    public Optional<Notification> findById(UUID notificationId) {
        throw new UnsupportedOperationException("TODO: load notification by ID");
    }

    /** TODO: Map to a persistence record, save it, and map the saved record back. */
    @Override
    public Notification save(Notification notification) {
        throw new UnsupportedOperationException("TODO: persist notification");
    }

    /** TODO: Query PENDING records and map them for retry eligibility evaluation. */
    @Override
    public List<Notification> findPendingForRetry() {
        throw new UnsupportedOperationException("TODO: load pending notifications");
    }
}
