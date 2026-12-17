package com.paylink.backend.features.paymentprocessing.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentTests {
    private Payment newPayment() {
        return Payment.initiate(UUID.randomUUID(), "PL-test", "key-test",
            new BigDecimal("20.00"), new BigDecimal("2.50"), Instant.now());
    }

    @Test
    void recordsLegalPaymentTransitionsAndIgnoresDuplicateSuccess() {
        Payment payment = newPayment();
        payment.holdFunds();
        payment.sendToBiller();
        payment.confirm();

        assertEquals(PaymentState.Completed, payment.getCurrentState());
        assertEquals(3, payment.getTransitions().size());
        assertNull(payment.confirm());
        assertThrows(IllegalStateException.class, payment::refund);
    }

    @Test
    void timeoutKeepsPaymentUnknownUntilAConfirmedOutcome() {
        Payment payment = newPayment();
        payment.holdFunds();
        payment.sendToBiller();
        payment.markUnknown();

        assertEquals(PaymentState.Unknown, payment.getCurrentState());
        assertThrows(IllegalStateException.class, payment::refund);
        payment.confirm();
        assertEquals(PaymentState.Completed, payment.getCurrentState());
    }

    @Test
    void definitiveFailureCanBeRefundedButUnknownCannot() {
        Payment payment = newPayment();
        payment.holdFunds();
        payment.sendToBiller();
        payment.fail("Biller refused the payment");
        payment.refund();

        assertEquals(PaymentState.Refunded, payment.getCurrentState());
        assertEquals("Biller refused the payment", payment.getOutcomeReason());
        assertNull(payment.refund());
    }
}
