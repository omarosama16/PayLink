package com.paylink.backend.features.paymentprocessing.application;

import java.util.Optional;

public interface PaymentCommissionQuery {
    Optional<PaymentCommissionDetails> findCommissionDetails(String paymentReference);
}
