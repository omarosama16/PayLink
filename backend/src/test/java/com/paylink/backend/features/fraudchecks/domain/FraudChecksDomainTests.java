package com.paylink.backend.features.fraudchecks.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.customer.domain.VerificationLevel;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.wallet.domain.Wallet;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FraudChecksDomainTests {
    private FeeAndLimitConfig config() {
        return new FeeAndLimitConfig(
            Map.of(VerificationLevel.BASIC, new BigDecimal("5000.00"),
                VerificationLevel.VERIFIED, new BigDecimal("30000.00")),
            new BigDecimal("5.00"), new BigDecimal("10000.00"),
            new BigDecimal("0.40"), 5, Duration.ofSeconds(60), Duration.ofMinutes(10),
            null, null, null, Instant.now(), List.of());
    }

    private Payment payment(String amount) {
        return Payment.initiate(UUID.randomUUID(), "PL-fraud", "key-fraud",
            new BigDecimal(amount), new BigDecimal("2.50"), Instant.now());
    }

    @Test
    void runsFraudCheckChainAcrossBlockedSingleDailyAndVelocityRules() {
        Customer customer = Customer.register("Sara", "01000000001");
        Wallet wallet = new Wallet();
        FeeAndLimitConfig cfg = config();

        FraudCheckHandler chain = new BlockedAccountCheck();
        FraudCheckHandler single = new SinglePaymentLimitCheck(cfg);
        FraudCheckHandler daily = new DailyLimitCheck(cfg, new BigDecimal("1000.00"));
        FraudCheckHandler velocity = new VelocityCheck(cfg, 4);
        chain.setNext(single).setNext(daily).setNext(velocity);

        assertTrue(chain.check(payment("100.00"), customer, wallet).allowed());

        // Single payment below minimum
        FraudCheckResult belowMin = chain.check(payment("4.00"), customer, wallet);
        assertFalse(belowMin.allowed());

        // Daily limit exceeded for basic user (1000 + 4500 > 5000)
        FraudCheckResult overDaily = chain.check(payment("4500.00"), customer, wallet);
        assertFalse(overDaily.allowed());

        // Verified customer raises daily limit to 30,000
        customer.upgradeToVerified();
        assertTrue(chain.check(payment("4500.00"), customer, wallet).allowed());

        // Velocity threshold exceeded (>= 5 attempts)
        FraudCheckHandler velocityExceeded = new VelocityCheck(cfg, 5);
        FraudCheckResult velocityResult = velocityExceeded.check(payment("50.00"), customer, wallet);
        assertFalse(velocityResult.allowed());
        assertNotNull(velocityResult.accountBlockDuration());
        assertEquals(Duration.ofMinutes(10), velocityResult.accountBlockDuration());

        // Blocked customer rejected
        customer.blockUntil(Instant.now().plusSeconds(300));
        FraudCheckResult blockedResult = chain.check(payment("50.00"), customer, wallet);
        assertFalse(blockedResult.allowed());
    }

    @Test
    void preventsCyclesInFraudCheckChain() {
        FraudCheckHandler first = new BlockedAccountCheck();
        FraudCheckHandler second = new SinglePaymentLimitCheck(config());
        first.setNext(second);
        assertThrows(IllegalArgumentException.class, () -> first.setNext(first));
        assertThrows(IllegalArgumentException.class, () -> second.setNext(first));
    }
}
