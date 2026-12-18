package com.paylink.backend.features.paymentprocessing.application.port;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Read models needed to apply payment risk rules without exposing persistence details. */
public interface PaymentRiskRepository {
    BigDecimal sumEligibleDailyAmount(UUID customerId, Instant start, Instant end);
    long countAttempts(UUID customerId, Instant start, Instant end);
    List<UnknownPayment> findOldestUnknownPayments(int limit);
    List<UnknownPayment> findDueUnknownPayments(int maxAttempts, Instant now, int limit);

    record UnknownPayment(UUID id, String reference, UUID serviceId, int retryCount) {}
}
