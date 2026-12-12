package com.paylink.backend.features.notifications.domain;

import java.util.UUID;

/** Contact details resolved for a customer before creating channel deliveries. */
public record NotificationRecipient(
    UUID customerId,
    String phoneNumber,
    String emailAddress,
    String pushToken
) {}
