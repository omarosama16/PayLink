package com.paylink.backend.features.feeconfig.domain;

import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import java.math.BigDecimal;
import java.util.Map;

public record FeeRule(
    FeeStrategyType strategyType,
    String billerCode,
    ServiceCategory serviceCategory,
    Map<String, BigDecimal> parameters,
    boolean enabled
) {}
