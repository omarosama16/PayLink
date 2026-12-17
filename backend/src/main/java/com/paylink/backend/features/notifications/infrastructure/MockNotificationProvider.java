package com.paylink.backend.features.notifications.infrastructure;

import com.paylink.backend.features.notifications.domain.Notification;
import com.paylink.backend.features.notifications.domain.NotificationDeliveryResult;
import com.paylink.backend.features.notifications.domain.NotificationProvider;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MockNotificationProvider implements NotificationProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(MockNotificationProvider.class);
    private final Set<String> failingChannels;

    public MockNotificationProvider(@Value("${paylink.notifications.mock-fail-channels:}") String failingChannels) {
        this.failingChannels = Arrays.stream(failingChannels.split(","))
            .map(String::trim).filter(value -> !value.isEmpty()).map(String::toUpperCase).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public NotificationDeliveryResult send(Notification notification) {
        if (failingChannels.contains(notification.channel().name()))
            return new NotificationDeliveryResult(false, null, "Mock " + notification.channel() + " provider is unavailable");
        String messageId = "MOCK-" + notification.id();
        LOGGER.info("Mock {} notification delivered to {}", notification.channel(), notification.recipient());
        return new NotificationDeliveryResult(true, messageId, null);
    }
}
