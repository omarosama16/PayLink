package com.paylink.backend.features.notifications.domain;

/** Result returned by an external notification provider adapter. */
public record NotificationDeliveryResult(
    boolean accepted,
    String providerMessageId,
    String failureReason
) {}
