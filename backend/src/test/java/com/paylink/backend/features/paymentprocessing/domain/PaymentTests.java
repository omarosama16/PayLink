package com.paylink.backend.features.paymentprocessing.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentTests {
    private Payment newPayment() {
        return Payment.initiate(UUID.randomUUID(), "PL-test", "key-test",
            new BigDecimal("20.00"), new BigDecimal("2.50"), "ACC-1", Map.of("meterNumber", "M-1"), Instant.now());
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
        assertNull(payment.getNextRetryAt());
        assertThrows(IllegalStateException.class, payment::refund);
        assertThrows(IllegalStateException.class, payment::holdFunds);
        assertThrows(IllegalStateException.class, payment::sendToBiller);
        assertThrows(IllegalStateException.class, payment::markUnknown);
        assertThrows(IllegalStateException.class, () -> payment.fail("too late"));
        assertThrows(IllegalStateException.class, () -> payment.reject("too late"));
    }

    @Test
    void timeoutKeepsPaymentUnknownUntilAConfirmedOutcome() {
        Payment payment = newPayment();
        payment.holdFunds();
        payment.sendToBiller();
        payment.markUnknown();

        RetryPolicy policy = RetryPolicy.defaultPolicy();
        Instant start = Instant.now();
        payment.scheduleInitialRetry(policy, start);
        assertEquals(0, payment.getRetryCount());
        assertEquals(start.plus(Duration.ofMinutes(1)), payment.getNextRetryAt());

        payment.recordRetryAttempt(policy, start);
        assertEquals(1, payment.getRetryCount());
        assertEquals(start.plus(Duration.ofMinutes(5)), payment.getNextRetryAt());

        payment.recordRetryAttempt(policy, start);
        assertEquals(2, payment.getRetryCount());
        assertEquals(start.plus(Duration.ofMinutes(15)), payment.getNextRetryAt());

        payment.recordRetryAttempt(policy, start);
        assertEquals(3, payment.getRetryCount());
        assertNull(payment.getNextRetryAt());

        assertEquals(PaymentState.Unknown, payment.getCurrentState());
        assertNull(payment.markUnknown());
        assertThrows(IllegalStateException.class, payment::refund);

        payment.confirm();
        assertEquals(PaymentState.Completed, payment.getCurrentState());
        assertNull(payment.getNextRetryAt());
    }

    @Test
    void definitiveFailureCanBeRefundedButUnknownCannot() {
        Payment payment = newPayment();
        payment.holdFunds();
        payment.sendToBiller();
        payment.fail();
        assertEquals("Biller refused the payment", payment.getOutcomeReason());
        assertNull(payment.fail("duplicate fail"));

        payment.refund();
        assertEquals(PaymentState.Refunded, payment.getCurrentState());
        assertNull(payment.refund());
        assertThrows(IllegalStateException.class, payment::confirm);
    }

    @Test
    void rejectedPaymentIsTerminalAndUnknownCanFailAndRefund() {
        Payment rejected = newPayment();
        rejected.reject();
        assertEquals(PaymentState.Rejected, rejected.getCurrentState());
        assertEquals("Payment rejected", rejected.getOutcomeReason());
        assertNull(rejected.reject("again"));
        assertThrows(IllegalStateException.class, rejected::holdFunds);

        Payment unknown = newPayment();
        unknown.holdFunds();
        unknown.sendToBiller();
        unknown.markUnknown();
        unknown.fail("Reconciliation confirmed not paid");
        unknown.refund();
        assertEquals(PaymentState.Refunded, unknown.getCurrentState());
    }

    @Test
    void validatesPaymentCreationAndRetryPolicyInvariants() {
        Instant now = Instant.now();
        assertThrows(IllegalArgumentException.class, () -> Payment.initiate(null, "PL-1", "k1",
            BigDecimal.TEN, BigDecimal.ZERO, now));
        assertThrows(IllegalArgumentException.class, () -> Payment.initiate(UUID.randomUUID(), " ", "k1",
            BigDecimal.TEN, BigDecimal.ZERO, now));
        assertThrows(IllegalArgumentException.class, () -> Payment.initiate(UUID.randomUUID(), "PL-1", "",
            BigDecimal.TEN, BigDecimal.ZERO, now));
        assertThrows(IllegalArgumentException.class, () -> Payment.initiate(UUID.randomUUID(), "PL-1", "k1",
            BigDecimal.ZERO, BigDecimal.ZERO, now));
        assertThrows(IllegalArgumentException.class, () -> Payment.initiate(UUID.randomUUID(), "PL-1", "k1",
            BigDecimal.TEN, new BigDecimal("-1.00"), now));

        Payment reconstituted = Payment.reconstitute(UUID.randomUUID(), "PL-2", "k2",
            new BigDecimal("10.00"), new BigDecimal("2.50"), new BigDecimal("12.50"),
            PaymentState.Initiated, List.of(), now, null, "ACC-2");
        assertNotNull(reconstituted.getId());
        assertEquals(new BigDecimal("12.50"), reconstituted.getTotalAmount());
        assertTrue(reconstituted.getAccountFields().isEmpty());

        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(2, List.of(Duration.ofMinutes(1))));
        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(1, List.of(Duration.ZERO)));
        assertThrows(IllegalArgumentException.class, () -> RetryPolicy.defaultPolicy().delayForAttempt(4));
    }
}
