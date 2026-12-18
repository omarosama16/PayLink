package com.paylink.backend.features.paymentprocessing.application;

import com.paylink.backend.features.billercatalog.application.BillerCatalogService;
import com.paylink.backend.features.billercatalog.application.BillerServiceContext;
import com.paylink.backend.features.billerintegration.application.BillerAdapterFactory;
import com.paylink.backend.features.customer.application.CustomerService;
import com.paylink.backend.features.customer.domain.Agent;
import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.feeconfig.application.FeeCalculator;
import com.paylink.backend.features.feeconfig.application.FeeConfigurationService;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.fraudchecks.domain.BlockedAccountCheck;
import com.paylink.backend.features.fraudchecks.domain.DailyLimitCheck;
import com.paylink.backend.features.fraudchecks.domain.FraudCheckHandler;
import com.paylink.backend.features.fraudchecks.domain.SinglePaymentLimitCheck;
import com.paylink.backend.features.fraudchecks.domain.VelocityCheck;
import com.paylink.backend.features.paymentprocessing.application.port.PaymentRiskRepository;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.RetryPolicy;
import com.paylink.backend.features.wallet.application.WalletService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class PaymentApplicationService {
    private static final Logger logger = LoggerFactory.getLogger(PaymentApplicationService.class);
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Africa/Cairo");
    private final PaymentService payments;
    private final CustomerService customers;
    private final BillerCatalogService catalog;
    private final FeeCalculator fees;
    private final FeeConfigurationService configurations;
    private final WalletService wallets;
    private final BillerAdapterFactory adapters;
    private final PaymentRiskRepository paymentRisk;

    public PaymentApplicationService(PaymentService payments, CustomerService customers, BillerCatalogService catalog,
        FeeCalculator fees, FeeConfigurationService configurations, WalletService wallets,
        BillerAdapterFactory adapters, PaymentRiskRepository paymentRisk) {
        this.payments = payments; this.customers = customers; this.catalog = catalog; this.fees = fees;
        this.configurations = configurations; this.wallets = wallets; this.adapters = adapters; this.paymentRisk = paymentRisk;
    }

    public Payment createPayment(CreatePaymentCommand command) {
        var duplicate = payments.findExistingPayment(command);
        if (duplicate.isPresent()) return duplicate.get();
        Customer customer = customers.getCustomer(command.customerId());
        BillerServiceContext context = catalog.getPaymentContext(command.serviceId());
        Agent agent = command.agentTerminalId() == null || command.agentTerminalId().isBlank()
            ? null : customers.getAgentByTerminalId(command.agentTerminalId());
        if (agent != null && agent.isBlockedAt(Instant.now())) {
            throw new IllegalStateException("Agent account is blocked");
        }
        if (command.amount() == null || command.amount().signum() <= 0)
            throw new IllegalArgumentException("Payment amount must be positive");
        FeeAndLimitConfig config = configurations.getActiveConfiguration();
        BigDecimal fee = fees.calculateFee(command.amount(), context.biller(), context.service());
        var wallet = wallets.getWallet(customer.getId());

        return payments.createAndProcessPayment(command, customer, context.service(), wallet.getId(), fee,
            agent == null ? null : agent.getId(), () -> buildFraudChecks(customer.getId(), config),
            adapters.getAdapter(context.biller()), command.accountReference(), command.fields());
    }

    private FraudCheckHandler buildFraudChecks(java.util.UUID customerId, FeeAndLimitConfig config) {
        Instant now = Instant.now();
        Instant dayStart = now.atZone(BUSINESS_ZONE).toLocalDate().atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant dayEnd = now.atZone(BUSINESS_ZONE).toLocalDate().plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        BigDecimal spentToday = paymentRisk.sumEligibleDailyAmount(customerId, dayStart, dayEnd);
        long recentAttempts = paymentRisk.countAttempts(customerId, now.minus(config.velocityWindow()), now.plusNanos(1));

        FraudCheckHandler checks = new BlockedAccountCheck();
        FraudCheckHandler singleLimit = new SinglePaymentLimitCheck(config);
        FraudCheckHandler dailyLimit = new DailyLimitCheck(config, spentToday);
        FraudCheckHandler velocity = new VelocityCheck(config, recentAttempts);
        checks.setNext(singleLimit);
        singleLimit.setNext(dailyLimit);
        dailyLimit.setNext(velocity);
        return checks;
    }

    public Payment getPayment(String reference) {
        return payments.getPayment(reference);
    }

    @Scheduled(fixedDelayString = "${paylink.payments.unknown-retry-interval-ms:60000}")
    public void retryUnknownPayments() {
        RetryPolicy policy = payments.getRetryPolicy();
        Instant now = Instant.now();
        for (var pending : paymentRisk.findDueUnknownPayments(policy.maxAttempts(), now, 100)) {
            try {
                BillerServiceContext context = catalog.getPaymentContext(pending.serviceId());
                int nextAttempt = pending.retryCount() + 1;
                RetryCommand command = new RetryCommand(pending.id(), nextAttempt, policy,
                    paymentId -> payments.retryUnknown(pending.reference(), adapters.getAdapter(context.biller())));
                command.execute();
            } catch (RuntimeException error) {
                logger.warn("Could not reconcile pending payment {}: {}", pending.reference(), error.getMessage());
            }
        }
    }
}
