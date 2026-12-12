package com.paylink.backend.features.notifications.application;

import com.paylink.backend.features.notifications.domain.NotificationRecipient;
import com.paylink.backend.features.paymentprocessing.domain.Payment;

/** Resolves the customer contact details used to create notification deliveries. */
public interface NotificationRecipientResolver {
    /**
     * TODO: Resolve the customer from the payment and return their phone, email,
     * push token, and customer identifier. Missing contact channels must be handled
     * explicitly instead of creating unusable deliveries.
     */
    NotificationRecipient resolve(Payment payment);
}
