package com.paylink.backend.features.paymentprocessing.domain;

import java.time.Duration;
import java.util.List;

public record RetryPolicy(int maxAttempts, List<Duration> retryDelays) {
    public RetryPolicy {
        if (maxAttempts < 1) throw new IllegalArgumentException("At least one retry attempt is required");
        if (retryDelays == null || retryDelays.size() != maxAttempts)
            throw new IllegalArgumentException("One configured delay is required for each retry attempt");
        retryDelays = List.copyOf(retryDelays);
        if (retryDelays.stream().anyMatch(delay -> delay == null || delay.isNegative() || delay.isZero()))
            throw new IllegalArgumentException("Retry delays must be positive");
    }

    public Duration delayForAttempt(int attempt) {
        if (attempt < 1 || attempt > maxAttempts) throw new IllegalArgumentException("Retry attempt is outside the configured limit");
        return retryDelays.get(attempt - 1);
    }

    public static RetryPolicy defaultPolicy() {
        return new RetryPolicy(3, List.of(
            Duration.ofMinutes(1),
            Duration.ofMinutes(5),
            Duration.ofMinutes(15)
        ));
    }
}
