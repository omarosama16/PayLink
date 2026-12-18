package com.paylink.backend.features.notifications.domain;

import java.time.Duration;
import java.util.List;

/**
 * Retry limits and delays for failed notification delivery.
 *
 * Configure the required three retries. Retry delay values are not specified by the
 * assignment and must be supplied by configuration rather than invented here.
 */
public record NotificationRetryPolicy(int maxRetries, List<Duration> retryDelays) {
    /** TODO: Validate that the retry limit and configured delays are consistent. */
    public NotificationRetryPolicy {
        if (maxRetries < 0 || retryDelays == null || retryDelays.size() < maxRetries)
            throw new IllegalArgumentException("Retry policy needs a non-negative limit and a delay for each retry");
        retryDelays = List.copyOf(retryDelays);
        if (retryDelays.stream().anyMatch(delay -> delay == null || delay.isNegative() || delay.isZero()))
            throw new IllegalArgumentException("Retry delays must be positive");
    }

    /**
     * TODO: Check whether another delivery attempt is allowed for the number of
     * attempts already made.
     */
    public boolean allowsRetry(int attemptsMade) {
        if (attemptsMade < 0) throw new IllegalArgumentException("Attempt count cannot be negative");
        return attemptsMade <= maxRetries;
    }

    /**
     * TODO: Return the configured delay before the next retry, validating the
     * attempt number and handling a missing configured delay explicitly.
     */
    public Duration delayBeforeRetry(int attemptsMade) {
        if (attemptsMade < 0 || attemptsMade >= maxRetries) throw new IllegalArgumentException("No retry delay is configured for this attempt");
        return retryDelays.get(attemptsMade);
    }
}
