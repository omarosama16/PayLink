package com.paylink.backend.features.notifications.application;

import com.paylink.backend.features.notifications.domain.NotificationRetryPolicy;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableAsync
@EnableScheduling
public class NotificationConfiguration {
    @Bean
    public NotificationRetryPolicy notificationRetryPolicy(
        @Value("${paylink.notifications.max-retries:3}") int maxRetries,
        @Value("${paylink.notifications.retry-delays:PT1M,PT5M,PT15M}") String configuredDelays
    ) {
        List<Duration> delays = Arrays.stream(configuredDelays.split(","))
            .map(String::trim).map(Duration::parse).toList();
        return new NotificationRetryPolicy(maxRetries, delays);
    }
}
