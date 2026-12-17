package com.paylink.backend.features.paymentprocessing.application.port;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReconciliationPaymentRepository {
    Optional<PaymentSnapshot> findByReference(String reference);
    List<PaymentSnapshot> findUnknownForSettlement(String billerCode, Instant start, Instant end);

    record PaymentSnapshot(UUID id, String reference, UUID serviceId, PaymentState state,
                           BigDecimal amount, String accountReference) {}
}
