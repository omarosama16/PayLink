package com.paylink.backend.features.feeconfig.application;

import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.feeconfig.domain.FeeStrategy;
import com.paylink.backend.features.feeconfig.domain.FeeRule;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class FeeCalculator {
    private final FeeConfigurationService configurations;

    public FeeCalculator(FeeConfigurationService configurations) {
        this.configurations = configurations;
    }

    public FeeStrategy selectStrategy(Biller biller, BillerService service) {
        if (biller == null || service == null) throw new IllegalArgumentException("Biller and service are required");
        FeeAndLimitConfig config = configurations.getActiveConfiguration();
        Instant now = Instant.now();
        if (config.promotionBillerCode() != null && biller.code().equalsIgnoreCase(config.promotionBillerCode())
            && config.activePromotionStart() != null && config.activePromotionEnd() != null
            && !now.isBefore(config.activePromotionStart()) && !now.isAfter(config.activePromotionEnd()))
            return new com.paylink.backend.features.feeconfig.domain.PromotionFeeStrategy();

        FeeRule rule = config.feeRules().stream().filter(FeeRule::enabled)
            .filter(candidate -> candidate.billerCode() == null || candidate.billerCode().equalsIgnoreCase(biller.code()))
            .filter(candidate -> candidate.serviceCategory() == null || candidate.serviceCategory() == service.category())
            .findFirst().orElse(null);
        if (rule == null) return defaultStrategy(service);
        return switch (rule.strategyType()) {
            case FIXED -> new com.paylink.backend.features.feeconfig.domain.FixedFeeStrategy(required(rule, "amount"));
            case PERCENTAGE -> new com.paylink.backend.features.feeconfig.domain.PercentageFeeStrategy(
                required(rule, "rate"), rule.parameters().getOrDefault("minimum", BigDecimal.ZERO));
            case TIERED -> new com.paylink.backend.features.feeconfig.domain.TieredFeeStrategy(
                required(rule, "threshold"), required(rule, "lowFee"), required(rule, "highFee"));
            case PROMOTION -> new com.paylink.backend.features.feeconfig.domain.PromotionFeeStrategy();
        };
    }

    public BigDecimal calculateFee(BigDecimal amount, Biller biller, BillerService service) {
        if (amount == null || amount.signum() < 0) throw new IllegalArgumentException("Amount cannot be negative");
        return selectStrategy(biller, service).calculateFee(amount).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private FeeStrategy defaultStrategy(BillerService service) {
        return switch (service.category()) {
            case ELECTRICITY, WATER -> new com.paylink.backend.features.feeconfig.domain.FixedFeeStrategy(new BigDecimal("2.50"));
            case MOBILE -> new com.paylink.backend.features.feeconfig.domain.PercentageFeeStrategy(new BigDecimal("0.015"), new BigDecimal("1.00"));
            case INTERNET -> new com.paylink.backend.features.feeconfig.domain.TieredFeeStrategy(
                new BigDecimal("200.00"), new BigDecimal("2.00"), new BigDecimal("4.00"));
        };
    }

    private BigDecimal required(FeeRule rule, String name) {
        BigDecimal value = rule.parameters().get(name);
        if (value == null) throw new IllegalStateException("Missing fee parameter: " + name);
        return value;
    }
}
