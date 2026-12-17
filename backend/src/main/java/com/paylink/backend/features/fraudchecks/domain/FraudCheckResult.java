package com.paylink.backend.features.fraudchecks.domain;

import java.time.Duration;

public record FraudCheckResult(boolean allowed, String reason, Duration accountBlockDuration) {
    public FraudCheckResult(boolean allowed, String reason) { this(allowed, reason, null); }
}
