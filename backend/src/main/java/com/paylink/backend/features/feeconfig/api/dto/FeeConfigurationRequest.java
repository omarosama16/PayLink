package com.paylink.backend.features.feeconfig.api.dto;

import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import com.paylink.backend.features.customer.domain.VerificationLevel;
import com.paylink.backend.features.feeconfig.domain.FeeRule;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record FeeConfigurationRequest(
    @NotNull BigDecimal basicDailyLimit,
    @NotNull BigDecimal verifiedDailyLimit,
    @NotNull @DecimalMin("0.00") BigDecimal minSinglePaymentAmount,
    @NotNull @DecimalMin("0.00") BigDecimal maxSinglePaymentAmount,
    @NotNull @DecimalMin("0.00") BigDecimal commissionRate,
    @Positive int velocityPaymentThreshold,
    @Positive long velocityWindowSeconds,
    @Positive long velocityBlockMinutes,
    String promotionBillerCode,
    Instant activePromotionStart,
    Instant activePromotionEnd,
    @NotNull List<@NotNull FeeRuleRequest> feeRules,
    @NotBlank String reason
) {
    public record FeeRuleRequest(@NotNull com.paylink.backend.features.feeconfig.domain.FeeStrategyType strategyType,
        String billerCode, ServiceCategory serviceCategory, @NotNull Map<String, BigDecimal> parameters, boolean enabled) {
        public FeeRule toDomain() {
            return new FeeRule(strategyType, billerCode, serviceCategory, parameters, enabled);
        }
    }
}
