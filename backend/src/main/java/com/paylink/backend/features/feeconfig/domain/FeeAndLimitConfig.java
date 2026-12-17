package com.paylink.backend.features.feeconfig.domain;

import com.paylink.backend.features.customer.domain.VerificationLevel;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.List;

public record FeeAndLimitConfig(
    Map<VerificationLevel, BigDecimal> dailyLimits,
    BigDecimal minSinglePaymentAmount,
    BigDecimal maxSinglePaymentAmount,
    BigDecimal commissionRate,
    int velocityPaymentThreshold,
    Duration velocityWindow,
    Duration velocityBlockDuration,
    String promotionBillerCode,
    Instant activePromotionStart,
    Instant activePromotionEnd,
    Instant updatedAt,
    List<FeeRule> feeRules
) {
    public FeeAndLimitConfig {
        dailyLimits = Map.copyOf(dailyLimits);
        feeRules = List.copyOf(feeRules);
        if (minSinglePaymentAmount == null || maxSinglePaymentAmount == null
            || minSinglePaymentAmount.signum() < 0 || maxSinglePaymentAmount.compareTo(minSinglePaymentAmount) < 0)
            throw new IllegalArgumentException("Valid single-payment limits are required");
        if (commissionRate == null || commissionRate.signum() < 0 || commissionRate.compareTo(java.math.BigDecimal.ONE) > 0)
            throw new IllegalArgumentException("Commission rate must be between 0 and 1");
        if (velocityPaymentThreshold < 1 || velocityWindow == null || velocityWindow.isNegative() || velocityWindow.isZero()
            || velocityBlockDuration == null || velocityBlockDuration.isNegative() || velocityBlockDuration.isZero())
            throw new IllegalArgumentException("Valid velocity settings are required");
    }
}
