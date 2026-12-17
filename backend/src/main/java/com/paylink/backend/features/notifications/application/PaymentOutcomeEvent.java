package com.paylink.backend.features.notifications.application;

import com.paylink.backend.features.paymentprocessing.domain.Payment;

public record PaymentOutcomeEvent(Payment payment, boolean completed) {}
