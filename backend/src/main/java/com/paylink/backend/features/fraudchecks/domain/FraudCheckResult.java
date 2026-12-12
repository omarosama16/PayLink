package com.paylink.backend.features.fraudchecks.domain;

public record FraudCheckResult(boolean allowed, String reason) {}
