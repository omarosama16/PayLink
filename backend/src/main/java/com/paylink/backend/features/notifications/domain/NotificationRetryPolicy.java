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
        retryDelays = List.copyOf(retryDelays);
    }

    /**
     * TODO: Check whether another delivery attempt is allowed for the number of
     * attempts already made.
     */
    public boolean allowsRetry(int attemptsMade) {
        throw new UnsupportedOperationException("TODO: evaluate notification retry limit");
    }

    /**
     * TODO: Return the configured delay before the next retry, validating the
     * attempt number and handling a missing configured delay explicitly.
     */
    public Duration delayBeforeRetry(int attemptsMade) {
        throw new UnsupportedOperationException("TODO: resolve notification retry delay");
    }
}
