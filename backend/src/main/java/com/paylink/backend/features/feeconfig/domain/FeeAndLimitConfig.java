package com.paylink.backend.features.feeconfig.domain;

import com.paylink.backend.features.customer.domain.VerificationLevel;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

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
    Instant updatedAt
) {}
