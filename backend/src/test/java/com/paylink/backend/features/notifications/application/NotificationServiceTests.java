package com.paylink.backend.features.notifications.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.paylink.backend.features.notifications.domain.Notification;
import com.paylink.backend.features.notifications.domain.NotificationChannel;
import com.paylink.backend.features.notifications.domain.NotificationDeliveryResult;
import com.paylink.backend.features.notifications.domain.NotificationProvider;
import com.paylink.backend.features.notifications.domain.NotificationRepository;
import com.paylink.backend.features.notifications.domain.NotificationRetryPolicy;
import com.paylink.backend.features.notifications.domain.NotificationStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTests {
    @Mock private NotificationRepository notifications;
    @Mock private NotificationProvider provider;
    @Mock private NotificationRecipientResolver recipients;

    @Test
    void retriesThreeTimesAfterInitialFailureThenMarksUndelivered() {
        when(notifications.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(provider.send(any())).thenReturn(new NotificationDeliveryResult(false, null, "Provider is down"));
        NotificationService service = new NotificationService(notifications, provider, recipients,
            new NotificationRetryPolicy(3, List.of(Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(15))));
        Notification current = Notification.pending(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            NotificationChannel.SMS, "+201000000000", "Payment failed", Instant.now());

        for (int retry = 1; retry <= 3; retry++) {
            current = service.deliver(current);
            assertEquals(NotificationStatus.PENDING, current.status());
            assertEquals(retry, current.retryCount());
        }

        current = service.deliver(current);

        assertEquals(NotificationStatus.UNDELIVERED, current.status());
        assertEquals(4, current.retryCount());
        verify(provider, times(4)).send(any());
    }
}
