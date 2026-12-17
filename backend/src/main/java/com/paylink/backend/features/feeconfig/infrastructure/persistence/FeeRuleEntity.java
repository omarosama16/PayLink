package com.paylink.backend.features.feeconfig.infrastructure.persistence;

import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import com.paylink.backend.features.feeconfig.domain.FeeStrategyType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "fee_rules")
public class FeeRuleEntity {
    @Id private UUID id;
    @Column(name = "config_id", nullable = false) private UUID configId;
    @Enumerated(EnumType.STRING) @Column(name = "strategy_type", nullable = false, length = 30) private FeeStrategyType strategyType;
    @Column(name = "biller_code", length = 50) private String billerCode;
    @Enumerated(EnumType.STRING) @Column(name = "service_category", length = 30) private ServiceCategory serviceCategory;
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable = false, columnDefinition = "jsonb") private Map<String, BigDecimal> parameters;
    @Column(nullable = false) private boolean enabled;

    protected FeeRuleEntity() {}
    public FeeRuleEntity(UUID id, UUID configId, FeeStrategyType strategyType, String billerCode,
                         ServiceCategory serviceCategory, Map<String, BigDecimal> parameters, boolean enabled) {
        this.id = id; this.configId = configId; this.strategyType = strategyType; this.billerCode = billerCode;
        this.serviceCategory = serviceCategory; this.parameters = Map.copyOf(parameters); this.enabled = enabled;
    }
    public UUID getId() { return id; }
    public UUID getConfigId() { return configId; }
    public FeeStrategyType getStrategyType() { return strategyType; }
    public String getBillerCode() { return billerCode; }
    public ServiceCategory getServiceCategory() { return serviceCategory; }
    public Map<String, BigDecimal> getParameters() { return parameters; }
    public boolean isEnabled() { return enabled; }
}
