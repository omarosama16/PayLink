package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ElectroCoV2RequestFactoryTests {
    private final ElectroCoV2RequestFactory requests = new ElectroCoV2RequestFactory("test-electroco-secret");

    @Test
    void signsV2PaymentUsingAccountIdAndIntegerPiastres() {
        Payment payment = Payment.initiate(UUID.randomUUID(), "PL-v2", "idempotency-v2",
            new BigDecimal("125.40"), new BigDecimal("2.50"), "meter-123",
            Map.of("meterNumber", "meter-123"), Instant.now());

        ElectroCoV2Request request = requests.payment(payment);

        assertEquals("meter-123", request.accountId());
        assertEquals(12540L, request.amountPiasters());
        assertTrue(requests.hasValidSignature(request));
        assertFalse(requests.hasValidSignature(new ElectroCoV2Request(
            request.paymentReference(), request.accountId(), 12541L, request.requestSignature()
        )));
    }

    @Test
    void rejectsAmountsThatCannotBeRepresentedInPiastres() {
        Payment payment = Payment.initiate(UUID.randomUUID(), "PL-v2", "idempotency-v2",
            new BigDecimal("1.001"), BigDecimal.ZERO, "meter-123", Map.of(), Instant.now());

        assertThrows(IllegalArgumentException.class, () -> requests.payment(payment));
    }
}
