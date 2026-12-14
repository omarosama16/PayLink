package com.paylink.backend.features.notifications.domain;

import com.paylink.backend.features.paymentprocessing.domain.Payment;

/**
 * Observer contract for terminal payment outcomes.
 *
 * Implementations must dispatch notification work independently so a provider
 * outage cannot roll back or delay payment completion.
 */
public interface PaymentEventListener {
    /** TODO: Queue SMS and PUSH receipt notifications for a completed payment. */
    void onPaymentCompleted(Payment payment);

    /** TODO: Queue SMS and PUSH failure notifications with a clear failure reason. */
    void onPaymentFailed(Payment payment);
}
