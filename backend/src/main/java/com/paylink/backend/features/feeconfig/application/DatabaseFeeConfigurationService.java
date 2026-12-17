package com.paylink.backend.features.feeconfig.application;

import com.paylink.backend.features.audit.application.AuditRecorder;
import com.paylink.backend.features.audit.domain.AuditLog;
import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import com.paylink.backend.features.customer.domain.VerificationLevel;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.feeconfig.domain.FeeRule;
import com.paylink.backend.features.feeconfig.infrastructure.persistence.FeeConfigEntity;
import com.paylink.backend.features.feeconfig.infrastructure.persistence.FeeConfigJpaRepository;
import com.paylink.backend.features.feeconfig.infrastructure.persistence.FeeRuleEntity;
import com.paylink.backend.features.feeconfig.infrastructure.persistence.FeeRuleJpaRepository;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DatabaseFeeConfigurationService implements FeeConfigurationService {
    private final FeeConfigJpaRepository configurations;
    private final FeeRuleJpaRepository rules;
    private final AuditRecorder audit;

    public DatabaseFeeConfigurationService(FeeConfigJpaRepository configurations, FeeRuleJpaRepository rules, AuditRecorder audit) {
        this.configurations = configurations; this.rules = rules; this.audit = audit;
    }

    @Override @Transactional(readOnly = true)
    public FeeAndLimitConfig getActiveConfiguration() {
        FeeConfigEntity row = configurations.findFirstByOrderByUpdatedAtDesc()
            .orElseThrow(() -> new ResourceNotFoundException("Fee configuration is missing"));
        return toDomain(row);
    }

    @Override @Transactional
    public FeeAndLimitConfig updateConfiguration(FeeAndLimitConfig configuration, UUID adminId, String reason) {
        if (configuration == null || adminId == null || reason == null || reason.isBlank())
            throw new IllegalArgumentException("Configuration, admin ID, and reason are required");
        var current = configurations.findFirstByOrderByUpdatedAtDesc().orElseGet(() -> new FeeConfigEntity(UUID.randomUUID()));
        current.update(configuration.dailyLimits().get(VerificationLevel.BASIC),
            configuration.dailyLimits().get(VerificationLevel.VERIFIED), configuration.minSinglePaymentAmount(),
            configuration.maxSinglePaymentAmount(), configuration.commissionRate(), configuration.velocityPaymentThreshold(),
            Math.toIntExact(configuration.velocityWindow().toSeconds()),
            Math.toIntExact(configuration.velocityBlockDuration().toMinutes()), configuration.promotionBillerCode(),
            configuration.activePromotionStart(), configuration.activePromotionEnd());
        FeeConfigEntity saved = configurations.save(current);
        rules.deleteAllByConfigId(saved.getId());
        rules.saveAll(configuration.feeRules().stream().map(rule -> toEntity(saved.getId(), rule)).toList());
        audit.record(new AuditLog(UUID.randomUUID(), adminId, "ADMIN", "FEE_CONFIGURATION_UPDATED", "FeeAndLimitConfig",
            saved.getId(), reason.trim(), Instant.now()));
        return toDomain(saved);
    }

    private FeeAndLimitConfig toDomain(FeeConfigEntity row) {
        Map<VerificationLevel, java.math.BigDecimal> limits = Map.of(
            VerificationLevel.BASIC, row.getBasicDailyLimit(), VerificationLevel.VERIFIED, row.getVerifiedDailyLimit());
        List<FeeRule> feeRules = rules.findAllByConfigIdAndEnabledTrue(row.getId()).stream()
            .map(rule -> new FeeRule(rule.getStrategyType(), rule.getBillerCode(), rule.getServiceCategory(), rule.getParameters(), rule.isEnabled())).toList();
        return new FeeAndLimitConfig(limits, row.getMinSinglePaymentAmount(), row.getMaxSinglePaymentAmount(),
            row.getCommissionRate(), row.getVelocityPaymentThreshold(), Duration.ofSeconds(row.getVelocityWindowSeconds()),
            Duration.ofMinutes(row.getVelocityBlockMinutes()), row.getPromotionBillerCode(), row.getActivePromotionStart(),
            row.getActivePromotionEnd(), row.getUpdatedAt(), feeRules);
    }

    private FeeRuleEntity toEntity(UUID configId, FeeRule rule) {
        return new FeeRuleEntity(UUID.randomUUID(), configId, rule.strategyType(), rule.billerCode(),
            rule.serviceCategory(), rule.parameters(), rule.enabled());
    }
}
