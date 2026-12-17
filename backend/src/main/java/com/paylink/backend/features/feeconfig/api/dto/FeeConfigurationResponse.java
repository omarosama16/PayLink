package com.paylink.backend.features.feeconfig.api.dto;

import com.paylink.backend.features.customer.domain.VerificationLevel;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.feeconfig.domain.FeeRule;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record FeeConfigurationResponse(Map<VerificationLevel, BigDecimal> dailyLimits,
    BigDecimal minSinglePaymentAmount, BigDecimal maxSinglePaymentAmount, BigDecimal commissionRate,
    int velocityPaymentThreshold, Duration velocityWindow, Duration velocityBlockDuration,
    String promotionBillerCode, Instant activePromotionStart, Instant activePromotionEnd,
    Instant updatedAt, List<FeeRule> feeRules) {
    public static FeeConfigurationResponse from(FeeAndLimitConfig config) {
        return new FeeConfigurationResponse(config.dailyLimits(), config.minSinglePaymentAmount(),
            config.maxSinglePaymentAmount(), config.commissionRate(), config.velocityPaymentThreshold(),
            config.velocityWindow(), config.velocityBlockDuration(), config.promotionBillerCode(),
            config.activePromotionStart(), config.activePromotionEnd(), config.updatedAt(), config.feeRules());
    }
}
