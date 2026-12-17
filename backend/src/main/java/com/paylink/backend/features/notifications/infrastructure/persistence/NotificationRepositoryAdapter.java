package com.paylink.backend.features.notifications.infrastructure.persistence;

import com.paylink.backend.features.notifications.domain.Notification;
import com.paylink.backend.features.notifications.domain.NotificationRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;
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
        return jpaRepository.findById(notificationId).map(mapper::toDomain);
    }

    /** TODO: Map to a persistence record, save it, and map the saved record back. */
    @Override
    public Notification save(Notification notification) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(notification)));
    }

    /** TODO: Query PENDING records and map them for retry eligibility evaluation. */
    @Override
    public List<Notification> findPendingForRetry() {
        return jpaRepository.findAllByStatusAndNextAttemptAtLessThanEqual(
            com.paylink.backend.features.notifications.domain.NotificationStatus.PENDING, Instant.now())
            .stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean existsForPayment(UUID paymentId, com.paylink.backend.features.notifications.domain.NotificationChannel channel,
                                    String template) {
        return jpaRepository.existsByPaymentIdAndChannelAndTemplate(paymentId, channel, template);
    }
}
