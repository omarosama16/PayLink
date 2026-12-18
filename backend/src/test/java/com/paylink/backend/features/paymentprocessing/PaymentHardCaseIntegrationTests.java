package com.paylink.backend.features.paymentprocessing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.backend.features.audit.infrastructure.persistence.AuditLogJpaRepository;
import com.paylink.backend.features.billerintegration.domain.BillerCallback;
import com.paylink.backend.features.billerintegration.infrastructure.adapter.TopUpNetAdapter;
import com.paylink.backend.features.customer.application.CustomerService;
import com.paylink.backend.features.customer.domain.Agent;
import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.notifications.application.NotificationService;
import com.paylink.backend.features.notifications.domain.Notification;
import com.paylink.backend.features.notifications.domain.NotificationChannel;
import com.paylink.backend.features.notifications.domain.NotificationDeliveryResult;
import com.paylink.backend.features.notifications.domain.NotificationProvider;
import com.paylink.backend.features.notifications.domain.NotificationRepository;
import com.paylink.backend.features.notifications.domain.NotificationRetryPolicy;
import com.paylink.backend.features.notifications.domain.NotificationStatus;
import com.paylink.backend.features.notifications.infrastructure.persistence.NotificationJpaRepository;
import com.paylink.backend.features.paymentprocessing.application.CreatePaymentCommand;
import com.paylink.backend.features.paymentprocessing.application.PaymentApplicationService;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.reconciliation.application.ReconciliationService;
import com.paylink.backend.features.reconciliation.domain.SettlementFile;
import com.paylink.backend.features.reconciliation.domain.SettlementRecord;
import com.paylink.backend.features.reconciliation.domain.SettlementStatus;
import com.paylink.backend.features.refund.application.RefundService;
import com.paylink.backend.features.refund.domain.RefundStatus;
import com.paylink.backend.features.wallet.application.WalletService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class PaymentHardCaseIntegrationTests {
    private static final UUID ELECTRICITY_SERVICE = UUID.fromString("00000000-0000-0000-0000-000000000201");
    private static final UUID WATER_SERVICE = UUID.fromString("00000000-0000-0000-0000-000000000202");
    private static final UUID MOBILE_SERVICE = UUID.fromString("00000000-0000-0000-0000-000000000203");
    private static final UUID INTERNET_SERVICE = UUID.fromString("00000000-0000-0000-0000-000000000204");

    @Autowired private CustomerService customers;
    @Autowired private WalletService wallets;
    @Autowired private PaymentApplicationService payments;
    @Autowired private TopUpNetAdapter topUpNet;
    @Autowired private ReconciliationService reconciliation;
    @Autowired private RefundService refunds;
    @Autowired private NotificationJpaRepository notificationRows;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AuditLogJpaRepository auditLogs;

    @Test
    void duplicateIdempotencyKeyReturnsTheOriginalPaymentAndChargesOnce() {
        Customer customer = customerWithBalance("duplicate", "100.00");
        CreatePaymentCommand command = payment(customer, ELECTRICITY_SERVICE, "duplicate-key-" + UUID.randomUUID(),
            "25.00", "meterNumber", "meter-duplicate", "SUCCESS");

        Payment first = payments.createPayment(command);
        Payment duplicate = payments.createPayment(command);

        assertEquals(first.getId(), duplicate.getId());
        assertEquals(PaymentState.Completed, duplicate.getCurrentState());
        assertEquals(new BigDecimal("72.50"), wallets.getWallet(customer.getId()).getAvailableBalance());
    }

    @Test
    void unknownBillerResultAndTimeoutKeepThePaymentAmountHeld() {
        Customer customer = customerWithBalance("unknown", "200.00");

        Payment unknown = payments.createPayment(payment(customer, ELECTRICITY_SERVICE,
            "unknown-key-" + UUID.randomUUID(), "25.00", "meterNumber", "meter-unknown", "UNKNOWN"));

        assertEquals(PaymentState.Unknown, unknown.getCurrentState());
        assertNotNull(unknown.getNextRetryAt());
        assertEquals(new BigDecimal("172.50"), wallets.getWallet(customer.getId()).getAvailableBalance());
        assertEquals(new BigDecimal("27.50"), wallets.getWallet(customer.getId()).getHeldBalance());

        // Real 12-second delay exceeding the 10-second live biller timeout (Hard Case #2)
        Payment timedOut = payments.createPayment(new CreatePaymentCommand(customer.getId(), ELECTRICITY_SERVICE,
            new BigDecimal("25.00"), "timeout-key-" + UUID.randomUUID(), "meter-timeout",
            Map.of("meterNumber", "meter-timeout", "mockDelayMs", "10500"), null));

        assertEquals(PaymentState.Unknown, timedOut.getCurrentState());
        assertEquals(new BigDecimal("145.00"), wallets.getWallet(customer.getId()).getAvailableBalance());
        assertEquals(new BigDecimal("55.00"), wallets.getWallet(customer.getId()).getHeldBalance());
    }

    @Test
    void definitiveBillerFailureReleasesTheHoldAndQueuesFailureNotification() throws Exception {
        Customer customer = customerWithBalance("failure", "100.00");

        Payment payment = payments.createPayment(new CreatePaymentCommand(customer.getId(), WATER_SERVICE,
            new BigDecimal("25.00"), "failure-key-" + UUID.randomUUID(), "water-123",
            Map.of("accountNumber", "water-123", "mockOutcome", "FAIL", "mockFailureReason", "Meter blocked"), null));

        assertEquals(PaymentState.Refunded, payment.getCurrentState());
        assertEquals(new BigDecimal("100.00"), wallets.getWallet(customer.getId()).getAvailableBalance());
        assertEquals(BigDecimal.ZERO.setScale(2), wallets.getWallet(customer.getId()).getHeldBalance());

        // Async @TransactionalEventListener dispatches SMS + PUSH notifications after commit
        boolean smsRecorded = false;
        for (int attempt = 0; attempt < 20; attempt++) {
            var list = notificationRows.findAllByPaymentId(payment.getId());
            if (list.stream().anyMatch(n -> n.getChannel() == NotificationChannel.SMS
                && n.getTemplate().contains("Meter blocked"))) {
                smsRecorded = true;
                break;
            }
            Thread.sleep(100);
        }
        assertTrue(smsRecorded);
    }

    @Test
    void smsFailureIsRetriedAndMarkedUndeliveredWithoutBlockingCompletedPayment() {
        Customer customer = customerWithBalance("sms-down", "100.00");
        Payment payment = payments.createPayment(payment(customer, ELECTRICITY_SERVICE,
            "sms-down-key-" + UUID.randomUUID(), "25.00", "meterNumber", "meter-sms", "SUCCESS"));
        assertEquals(PaymentState.Completed, payment.getCurrentState());

        NotificationProvider failingSms = notification ->
            new NotificationDeliveryResult(false, null, "SMS gateway unavailable");
        NotificationService failingService = new NotificationService(notificationRepository, failingSms,
            p -> new com.paylink.backend.features.notifications.domain.NotificationRecipient(
                customer.getId(), customer.getPhone(), null, null),
            new NotificationRetryPolicy(3, List.of(Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(15))));

        Notification current = notificationRepository.save(Notification.pending(
            UUID.randomUUID(), customer.getId(), payment.getId(),
            NotificationChannel.SMS, customer.getPhone(), "Payment completed: " + payment.getReference(), Instant.now()));
        for (int i = 0; i < 4; i++) {
            current = failingService.deliver(current);
        }
        assertEquals(NotificationStatus.UNDELIVERED, current.status());
        assertEquals(PaymentState.Completed, payments.getPayment(payment.getReference()).getCurrentState());
    }

    @Test
    void simultaneousPaymentsCannotSpendTheSameWalletFundsTwice() throws Exception {
        Customer customer = customerWithBalance("concurrent", "52.50");
        String suffix = UUID.randomUUID().toString();
        CreatePaymentCommand first = payment(customer, ELECTRICITY_SERVICE, "concurrent-a-" + suffix,
            "50.00", "meterNumber", "meter-a-" + suffix, "SUCCESS");
        CreatePaymentCommand second = payment(customer, ELECTRICITY_SERVICE, "concurrent-b-" + suffix,
            "50.00", "meterNumber", "meter-b-" + suffix, "SUCCESS");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Payment> firstResult = executor.submit(() -> submitTogether(first, ready, start));
            Future<Payment> secondResult = executor.submit(() -> submitTogether(second, ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            List<PaymentState> states = List.of(firstResult.get(15, TimeUnit.SECONDS).getCurrentState(),
                secondResult.get(15, TimeUnit.SECONDS).getCurrentState());

            assertEquals(1, states.stream().filter(state -> state == PaymentState.Completed).count());
            assertEquals(1, states.stream().filter(state -> state == PaymentState.Rejected).count());
            assertEquals(BigDecimal.ZERO.setScale(2), wallets.getWallet(customer.getId()).getAvailableBalance());
            assertEquals(BigDecimal.ZERO.setScale(2), wallets.getWallet(customer.getId()).getHeldBalance());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void duplicateTopUpNetCallbacksDoNotCaptureTheHoldTwice() {
        Customer customer = customerWithBalance("callback", "100.00");
        Payment payment = payments.createPayment(payment(customer, MOBILE_SERVICE,
            "callback-key-" + UUID.randomUUID(), "25.00", "phoneNumber", "01000000000", "SUCCESS"));
        assertEquals(PaymentState.Unknown, payment.getCurrentState());
        BillerCallback callback = new BillerCallback(payment.getReference(), PaymentState.Completed,
            Instant.now(), "Provider confirmed payment");

        topUpNet.handleCallback(callback);
        topUpNet.handleCallback(callback);

        assertEquals(PaymentState.Completed, payments.getPayment(payment.getReference()).getCurrentState());
        assertEquals(new BigDecimal("74.00"), wallets.getWallet(customer.getId()).getAvailableBalance());
        assertEquals(BigDecimal.ZERO.setScale(2), wallets.getWallet(customer.getId()).getHeldBalance());
        assertTrue(auditLogs.findTop100ByTargetIdOrderByCreatedAtDesc(payment.getId()).stream()
            .anyMatch(log -> "DUPLICATE_BILLER_CALLBACK_IGNORED".equals(log.getAction())));
    }

    @Test
    void settlementConflictIsReportedForAFailedPaymentAndMissingUnknownIsRefunded() {
        Customer customer = customerWithBalance("reconciliation", "200.00");
        Payment failedPayment = payments.createPayment(payment(customer, WATER_SERVICE,
            "reconciliation-key-" + UUID.randomUUID(), "25.00", "accountNumber", "water-reconcile", "FAIL"));
        Payment netcoUnknown = payments.createPayment(payment(customer, INTERNET_SERVICE,
            "netco-missing-" + UUID.randomUUID(), "50.00", "accountNumber", "net-100", "SUCCESS"));
        assertEquals(PaymentState.Unknown, netcoUnknown.getCurrentState());

        var waterReport = reconciliation.reconcile(new SettlementFile(UUID.randomUUID(), "AQUACO", LocalDate.now(),
            List.of(new SettlementRecord("AQUA-" + failedPayment.getReference(), failedPayment.getReference(),
                new BigDecimal("25.00"), SettlementStatus.PAID))));
        assertEquals(PaymentState.Refunded, failedPayment.getCurrentState());
        assertEquals(1, waterReport.discrepancyCount());

        // NetCo payment missing from settlement file -> transitioned Unknown -> Failed -> Refunded
        reconciliation.reconcile(new SettlementFile(UUID.randomUUID(), "NETCO", LocalDate.now(), List.of()));
        assertEquals(PaymentState.Refunded, payments.getPayment(netcoUnknown.getReference()).getCurrentState());
    }

    @Test
    void agentEarnsCommissionOnCompletionAndApprovedRefundCompletesEvenIfAgentSpentCommission() {
        String agentPhone = "010" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000));
        Agent agent = customers.registerAgent("Shop Agent", agentPhone, "TERM-" + UUID.randomUUID().toString().substring(0, 6), "agent-pass-123");
        Customer customer = customerWithBalance("agent-cust", "100.00");

        Payment paid = payments.createPayment(new CreatePaymentCommand(customer.getId(), ELECTRICITY_SERVICE,
            new BigDecimal("50.00"), "agent-pay-" + UUID.randomUUID(), "meter-agent-1",
            Map.of("meterNumber", "meter-agent-1", "mockOutcome", "SUCCESS"), agent.getTerminalId()));

        assertEquals(PaymentState.Completed, paid.getCurrentState());
        // Fee = 2.50, 40% commission = 1.00
        assertEquals(new BigDecimal("1.00"), wallets.getWallet(agent.getId()).getAvailableBalance());

        // Agent spends commission on a hold before customer requests refund
        wallets.hold(agent.getId(), new BigDecimal("1.00"), "agent-spend-" + UUID.randomUUID());

        var refund = refunds.request(paid.getId(), customer.getId(), "Biller double charge");
        var approved = refunds.approve(refund.id(), UUID.randomUUID(), "SUPPORT");
        assertEquals(RefundStatus.COMPLETED, approved.status());
        assertEquals(new BigDecimal("100.00"), wallets.getWallet(customer.getId()).getAvailableBalance());
    }

    private Customer customerWithBalance(String name, String amount) {
        String phone = "010" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000));
        Customer customer = customers.register("Test " + name, phone, "test-password-123");
        wallets.topUp(customer.getId(), new BigDecimal(amount), "test-topup-" + UUID.randomUUID());
        return customer;
    }

    private CreatePaymentCommand payment(Customer customer, UUID serviceId, String idempotencyKey,
                                         String amount, String fieldName, String fieldValue, String outcome) {
        return new CreatePaymentCommand(customer.getId(), serviceId, new BigDecimal(amount), idempotencyKey,
            fieldValue, Map.of(fieldName, fieldValue, "mockOutcome", outcome), null);
    }

    private Payment submitTogether(CreatePaymentCommand command, CountDownLatch ready, CountDownLatch start)
        throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Concurrent test did not start");
        return payments.createPayment(command);
    }
}
