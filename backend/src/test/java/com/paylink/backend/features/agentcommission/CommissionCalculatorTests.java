package com.paylink.backend.features.agentcommission;

import com.paylink.backend.features.agentcommission.application.CommissionCalculator;
import com.paylink.backend.features.customer.domain.VerificationLevel;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CommissionCalculatorTests {
    private CommissionCalculator calculator() {
        FeeAndLimitConfig config = new FeeAndLimitConfig(
            Map.of(VerificationLevel.BASIC, new BigDecimal("1000.00")),
            new BigDecimal("5.00"), new BigDecimal("10000.00"), new BigDecimal("0.4000"),
            5, Duration.ofMinutes(1), Duration.ofMinutes(10), null, null, null, Instant.now()
        );
        return new CommissionCalculator(config);
    }

    @Test void calculatesFortyPercentUsingCurrencyScale() {
        assertEquals(new BigDecimal("1.00"), calculator().calculateCommission(new BigDecimal("2.50")));
    }

    @Test void zeroFeePromotionProducesZeroCommission() {
        assertEquals(new BigDecimal("0.00"), calculator().calculateCommission(BigDecimal.ZERO));
    }
}
