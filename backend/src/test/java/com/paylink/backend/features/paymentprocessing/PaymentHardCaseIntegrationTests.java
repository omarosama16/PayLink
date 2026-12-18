package com.paylink.backend.features.paymentprocessing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.backend.features.audit.infrastructure.persistence.AuditLogJpaRepository;
import com.paylink.backend.features.billerintegration.domain.BillerCallback;
import com.paylink.backend.features.billerintegration.infrastructure.adapter.TopUpNetAdapter;
import com.paylink.backend.features.billinquiry.application.BillInquiryService;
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
import com.paylink.backend.features.wallet.domain.LedgerEntryType;
import com.paylink.backend.shared.security.CustomerUserDetailsService;
import com.paylink.backend.shared.security.OwnershipAuthorization;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentHardCaseIntegrationTests {
    private static final UUID ELECTRICITY_SERVICE = UUID.fromString("00000000-0000-0000-0000-000000000201");
    private static final UUID WATER_SERVICE = UUID.fromString("00000000-0000-0000-0000-000000000202");
    private static final UUID MOBILE_SERVICE = UUID.fromString("00000000-0000-0000-0000-000000000203");
    private static final UUID INTERNET_SERVICE = UUID.fromString("00000000-0000-0000-0000-000000000204");

    @Autowired private CustomerService customers;
    @Autowired private WalletService wallets;
    @Autowired private PaymentApplicationService payments;
    @Autowired private BillInquiryService billInquiries;
    @Autowired private TopUpNetAdapter topUpNet;
    @Autowired private ReconciliationService reconciliation;
    @Autowired private RefundService refunds;
    @Autowired private NotificationJpaRepository notificationRows;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AuditLogJpaRepository auditLogs;
    @Autowired private CustomerUserDetailsService userDetailsService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private OwnershipAuthorization ownership;
    @Autowired private MockMvc mvc;

    @Test
    void seededAccountsAuthenticateWithTheirExpectedRoles() {
        assertSeededAccount("+201000000001", "password123", "CUSTOMER");
        assertSeededAccount("+201000000002", "password123", "CUSTOMER");
        assertSeededAccount("+201000000003", "password123", "CUSTOMER");
        assertSeededAccount("+201000000004", "password123", "AGENT");
        assertSeededAccount("+201000000005", "password123", "AGENT");
        assertSeededAccount("+201000000006", "password123", "AGENT");
        assertSeededAccount("+201000000007", "password123", "AGENT");
        assertSeededAccount("admin", "PayLinkAdmin2026!", "ADMIN");
        assertSeededAccount("support", "PayLinkSupport2026!", "SUPPORT");

        assertThrows(UsernameNotFoundException.class,
            () -> userDetailsService.loadUserByUsername("+200000000000"));
    }

    @Test
    void seededRolePermissionsKeepCustomerWalletsPrivateAndAllowAgentCashTopUp() {
        UUID saraId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID ahmedId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        Authentication sara = authentication("+201000000001", "CUSTOMER");
        Authentication agent = authentication("+201000000004", "AGENT");
        Authentication support = authentication("support", "SUPPORT");
        Authentication admin = authentication("admin", "ADMIN");

        assertTrue(ownership.canAccessCustomer(saraId, sara));
        assertFalse(ownership.canAccessCustomer(ahmedId, sara));
        assertTrue(ownership.canTopUpCustomer(saraId, "CARD", sara));
        assertFalse(ownership.canTopUpCustomer(ahmedId, "CARD", sara));
        assertTrue(ownership.canTopUpCustomer(saraId, "CASH", agent));
        assertFalse(ownership.canAccessCustomer(saraId, agent));
        assertTrue(ownership.canAccessCustomer(saraId, support));
        assertTrue(ownership.canAccessCustomer(saraId, admin));
    }

    @Test
    void platformRevenueWalletCannotReceiveCustomerTopUps() {
        UUID revenueCustomerId = UUID.fromString("00000000-0000-0000-0000-000000000099");

        assertThrows(IllegalArgumentException.class, () -> wallets.topUp(revenueCustomerId,
            new BigDecimal("1.00"), "revenue-topup-edge", "CASH", UUID.randomUUID(), "AGENT"));
    }

    @Test
    void singlePaymentAndDailyLimitsRejectWithClearReasons() {
        Customer overSingleLimit = customerWithBalance("single-limit", "20000.00");
        Payment tooLarge = payments.createPayment(payment(overSingleLimit, ELECTRICITY_SERVICE,
            "single-limit-" + UUID.randomUUID(), "10001.00", "meterNumber", "meter-over-limit", "SUCCESS"));
        assertEquals(PaymentState.Rejected, tooLarge.getCurrentState());
        assertTrue(tooLarge.getOutcomeReason().contains("exceeds the maximum of 10000.00"));
        assertEquals(new BigDecimal("20000.00"), wallets.getWallet(overSingleLimit.getId()).getAvailableBalance());

        Customer dailyLimit = customerWithBalance("daily-limit", "10000.00");
        Payment withinSingleLimit = payments.createPayment(payment(dailyLimit, ELECTRICITY_SERVICE,
            "daily-under-" + UUID.randomUUID(), "4900.00", "meterNumber", "meter-under-daily", "SUCCESS"));
        assertEquals(PaymentState.Completed, withinSingleLimit.getCurrentState(), withinSingleLimit.getOutcomeReason());

        Payment overDailyLimit = payments.createPayment(payment(dailyLimit, ELECTRICITY_SERVICE,
            "daily-over-" + UUID.randomUUID(), "200.00", "meterNumber", "meter-over-daily", "SUCCESS"));
        assertEquals(PaymentState.Rejected, overDailyLimit.getCurrentState());
        assertTrue(overDailyLimit.getOutcomeReason().contains("Daily payment limit of 5000.00 would be exceeded"));
    }

    @Test
    void everyWalletMovementHasAnAuditRecordWithAReason() {
        Customer customer = customerWithBalance("audit-coverage", "100.00");
        Payment completed = payments.createPayment(payment(customer, ELECTRICITY_SERVICE,
            "audit-coverage-" + UUID.randomUUID(), "25.00", "meterNumber", "meter-audit", "SUCCESS"));
        assertEquals(PaymentState.Completed, completed.getCurrentState());

        var entries = wallets.getWallet(customer.getId()).getEntries();
        assertFalse(entries.isEmpty());
        for (var entry : entries) {
            var records = auditLogs.findTop100ByTargetIdOrderByCreatedAtDesc(entry.id()).stream()
                .filter(audit -> "LedgerEntry".equals(audit.getTargetEntity()))
                .filter(audit -> entry.type().name().equals(audit.getAction()))
                .toList();
            assertEquals(1, records.size(), "Each ledger entry must have exactly one audit row");
            assertFalse(records.getFirst().getReason().isBlank(), "Money movement audit must include a reason");
            assertNotNull(records.getFirst().getCreatedAt());
        }
    }

    @Test
    void electroCoBillInquiryP95StaysBelowTwoSeconds() {
        for (int i = 0; i < 3; i++) {
            billInquiries.inquire(ELECTRICITY_SERVICE, "meter-inquiry-warmup",
                Map.of("meterNumber", "meter-inquiry-warmup"));
        }

        long[] elapsedNanos = new long[20];
        for (int i = 0; i < elapsedNanos.length; i++) {
            String account = "meter-inquiry-" + i;
            long start = System.nanoTime();
            billInquiries.inquire(ELECTRICITY_SERVICE, account, Map.of("meterNumber", account));
            elapsedNanos[i] = System.nanoTime() - start;
        }
        java.util.Arrays.sort(elapsedNanos);
        long p95Millis = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(elapsedNanos[18]);
        assertTrue(p95Millis < 2_000, "ElectroCo inquiry p95 was " + p95Millis + " ms");
    }

    @Test
    void agentCashTopUpCreditsOnlyTheCustomerLedgerAndAuditsTheAgent() {
        String phone = "010" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000));
        Customer target = customers.register("Test agent cash", phone, "test-password-123");
        Agent agent = customers.getAgentByTerminalId("TERM-001");
        BigDecimal amount = new BigDecimal("25.00");

        var entry = wallets.topUp(target.getId(), amount, "agent-cash-" + UUID.randomUUID(), "CASH",
            agent.getId(), "AGENT");

        var wallet = wallets.getWallet(target.getId());
        assertEquals(amount, wallet.getAvailableBalance());
        assertEquals(1, wallet.getEntries().size());
        assertEquals(LedgerEntryType.TOP_UP, wallet.getEntries().get(0).type());
        assertTrue(auditLogs.findTop100ByTargetIdOrderByCreatedAtDesc(entry.id()).stream()
            .anyMatch(audit -> agent.getId().equals(audit.getActorId())
                && "AGENT".equals(audit.getActorRole()) && "TOP_UP".equals(audit.getAction())));
    }

    @Test
    void httpAuthorizationMatrixCoversAllSeededRolesWithoutChangingBalances() throws Exception {
        String sara = basic("+201000000001", "password123");
        String ahmed = basic("+201000000002", "password123");
        String agent = basic("+201000000004", "password123");
        String admin = basic("admin", "PayLinkAdmin2026!");
        String support = basic("support", "PayLinkSupport2026!");
        String saraWallet = "/api/wallets/11111111-1111-1111-1111-111111111111";
        String ahmedWallet = "/api/wallets/22222222-2222-2222-2222-222222222222";
        String revenueWallet = "/api/wallets/00000000-0000-0000-0000-000000000099";

        mvc.perform(get("/api/customers/me").header("Authorization", sara)).andExpect(status().isOk());
        mvc.perform(get("/api/customers/me").header("Authorization", ahmed)).andExpect(status().isOk());
        mvc.perform(get("/api/customers/me").header("Authorization", agent)).andExpect(status().isOk());
        mvc.perform(get("/api/customers/me").header("Authorization", admin)).andExpect(status().isOk());
        mvc.perform(get("/api/customers/me").header("Authorization", support)).andExpect(status().isOk());

        mvc.perform(get(saraWallet).header("Authorization", sara)).andExpect(status().isOk());
        mvc.perform(get(ahmedWallet).header("Authorization", sara)).andExpect(status().isForbidden());
        mvc.perform(get(saraWallet).header("Authorization", agent)).andExpect(status().isForbidden());
        mvc.perform(get(saraWallet).header("Authorization", admin)).andExpect(status().isOk());
        mvc.perform(get(saraWallet).header("Authorization", support)).andExpect(status().isOk());
        mvc.perform(get(saraWallet)).andExpect(status().isUnauthorized());

        mvc.perform(get("/api/customers/by-phone").param("phone", "+201000000001")
            .header("Authorization", agent)).andExpect(status().isOk());
        mvc.perform(get("/api/customers/by-phone").param("phone", "+201000000001")
            .header("Authorization", sara)).andExpect(status().isForbidden());

        String failedCard = "{\"amount\":25,\"reference\":\"permission-card\",\"method\":\"CARD\",\"simulateFailure\":true}";
        String failedCash = "{\"amount\":25,\"reference\":\"permission-cash\",\"method\":\"CASH\",\"simulateFailure\":true}";
        mvc.perform(post(saraWallet + "/top-ups").header("Authorization", sara)
            .contentType(MediaType.APPLICATION_JSON).content(failedCard)).andExpect(status().isPaymentRequired());
        mvc.perform(post(ahmedWallet + "/top-ups").header("Authorization", sara)
            .contentType(MediaType.APPLICATION_JSON).content(failedCard)).andExpect(status().isForbidden());
        mvc.perform(post(saraWallet + "/top-ups").header("Authorization", sara)
            .contentType(MediaType.APPLICATION_JSON).content(failedCash)).andExpect(status().isForbidden());
        mvc.perform(post(saraWallet + "/top-ups").header("Authorization", agent)
            .contentType(MediaType.APPLICATION_JSON).content(failedCash)).andExpect(status().isBadRequest());
        mvc.perform(post(saraWallet + "/top-ups").header("Authorization", agent)
            .contentType(MediaType.APPLICATION_JSON).content(failedCard)).andExpect(status().isForbidden());
        mvc.perform(post(saraWallet + "/top-ups").header("Authorization", support)
            .contentType(MediaType.APPLICATION_JSON).content(failedCash)).andExpect(status().isForbidden());
        mvc.perform(post(saraWallet + "/top-ups").header("Authorization", admin)
            .contentType(MediaType.APPLICATION_JSON).content(failedCard)).andExpect(status().isForbidden());
        mvc.perform(post("/api/wallets/44444444-4444-4444-4444-444444444444/top-ups")
            .header("Authorization", agent).contentType(MediaType.APPLICATION_JSON).content(failedCash))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/wallets/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa/top-ups")
            .header("Authorization", agent).contentType(MediaType.APPLICATION_JSON).content(failedCash))
            .andExpect(status().isForbidden());
        mvc.perform(post(revenueWallet + "/top-ups").header("Authorization", agent)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"amount\":25,\"reference\":\"revenue-http-edge\",\"method\":\"CASH\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post(saraWallet + "/top-ups").header("Authorization", support)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"amount\":0,\"reference\":\"zero-http-edge\",\"method\":\"CASH\"}"))
            .andExpect(status().isBadRequest());
    }

    private String basic(String username, String password) {
        String credentials = Base64.getEncoder().encodeToString(
            (username + ":" + password).getBytes(StandardCharsets.UTF_8));
        return "Basic " + credentials;
    }

    private void assertSeededAccount(String username, String password, String expectedRole) {
        UserDetails user = userDetailsService.loadUserByUsername(username);
        assertTrue(user.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_" + expectedRole)), username);
        assertTrue(passwordEncoder.matches(password, user.getPassword()), username + " password hash");
    }

    private Authentication authentication(String username, String role) {
        return new UsernamePasswordAuthenticationToken(username, "",
            List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    @Test
    void duplicateIdempotencyKeyReturnsTheOriginalPaymentAndChargesOnce() {
        Customer customer = customerWithBalance("duplicate", "100.00");
        CreatePaymentCommand command = payment(customer, ELECTRICITY_SERVICE, "duplicate-key-" + UUID.randomUUID(),
            "25.00", "meterNumber", "meter-duplicate", "SUCCESS");

        Payment first = payments.createPayment(command);
        Payment duplicate = payments.createPayment(command);

        assertEquals(first.getId(), duplicate.getId());
        assertEquals(PaymentState.Completed, duplicate.getCurrentState());
        var wallet = wallets.getWallet(customer.getId());
        assertEquals(new BigDecimal("72.50"), wallet.getAvailableBalance());
        assertTrue(wallet.getEntries().get(0).createdAt()
            .isAfter(wallet.getEntries().get(wallet.getEntries().size() - 1).createdAt()));

        var history = payments.getPayment(first.getReference()).getTransitions();
        assertTrue(history.get(0).occurredAt()
            .isAfter(history.get(history.size() - 1).occurredAt()));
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
