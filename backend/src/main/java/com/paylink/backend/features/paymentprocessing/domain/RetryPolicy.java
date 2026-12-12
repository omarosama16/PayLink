package com.paylink.backend.features.paymentprocessing.domain;

import java.time.Duration;
import java.util.List;

public record RetryPolicy(int maxAttempts, List<Duration> retryDelays) {
    public static RetryPolicy defaultPolicy() {
        return new RetryPolicy(3, List.of(
            Duration.ofMinutes(1),
            Duration.ofMinutes(5),
            Duration.ofMinutes(15)
        ));
    }
}
