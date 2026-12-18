package com.paylink.backend.features.notifications.application;

import com.paylink.backend.features.notifications.domain.NotificationRecipient;
import com.paylink.backend.features.paymentprocessing.domain.Payment;

/** Resolves the customer contact details used to create notification deliveries. */
public interface NotificationRecipientResolver {
    /**
     * Resolve the customer and available contact channels for a payment.
     * Missing destinations must not produce unusable deliveries.
     */
    NotificationRecipient resolve(Payment payment);
}
