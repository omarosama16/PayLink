package com.paylink.backend.features.feeconfig.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import com.paylink.backend.features.customer.domain.VerificationLevel;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FeeDomainTests {
    @Test
    void calculatesFixedPercentageTieredAndPromotionalFees() {
        FeeStrategy fixed = new FixedFeeStrategy(new BigDecimal("2.50"));
        assertEquals(new BigDecimal("2.50"), fixed.calculateFee(new BigDecimal("350.00")));

        FeeStrategy percentage = new PercentageFeeStrategy(new BigDecimal("0.015"), new BigDecimal("1.00"));
        assertEquals(new BigDecimal("1.00"), percentage.calculateFee(new BigDecimal("20.00")));
        assertEquals(new BigDecimal("1.50"), percentage.calculateFee(new BigDecimal("100.00")));

        FeeStrategy tiered = new TieredFeeStrategy(
            new BigDecimal("200.00"), new BigDecimal("2.00"), new BigDecimal("4.00"));
        assertEquals(new BigDecimal("2.00"), tiered.calculateFee(new BigDecimal("200.00")));
        assertEquals(new BigDecimal("4.00"), tiered.calculateFee(new BigDecimal("200.01")));

        FeeStrategy promo = new PromotionFeeStrategy();
        assertEquals(new BigDecimal("0.00"), promo.calculateFee(new BigDecimal("500.00")));
    }

    @Test
    void validatesFeeRuleAndConfigurationRecords() {
        FeeRule rule = new FeeRule(FeeStrategyType.FIXED, "ELECTROCO", ServiceCategory.ELECTRICITY,
            Map.of("amount", new BigDecimal("2.50")), true);
        assertTrue(rule.enabled());
        assertEquals(FeeStrategyType.FIXED, rule.strategyType());

        Instant now = Instant.now();
        FeeAndLimitConfig config = new FeeAndLimitConfig(
            Map.of(VerificationLevel.BASIC, new BigDecimal("5000.00"),
                VerificationLevel.VERIFIED, new BigDecimal("30000.00")),
            new BigDecimal("5.00"), new BigDecimal("10000.00"),
            new BigDecimal("0.4000"), 5, Duration.ofSeconds(60), Duration.ofMinutes(10),
            "ELECTROCO", now.minusSeconds(60), now.plusSeconds(60), now, List.of(rule));
        assertEquals(new BigDecimal("5000.00"), config.dailyLimits().get(VerificationLevel.BASIC));
        assertEquals(new BigDecimal("30000.00"), config.dailyLimits().get(VerificationLevel.VERIFIED));
        assertEquals("ELECTROCO", config.promotionBillerCode());
        assertFalse(config.feeRules().isEmpty());

        assertThrows(IllegalArgumentException.class, () -> new FeeAndLimitConfig(
            Map.of(VerificationLevel.BASIC, new BigDecimal("5000.00")),
            new BigDecimal("15.00"), new BigDecimal("10.00"),
            new BigDecimal("0.40"), 5, Duration.ofSeconds(60), Duration.ofMinutes(10),
            null, null, null, now, List.of()));
    }
}
