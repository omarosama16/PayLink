package com.paylink.backend.features.billercatalog.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record BillerService(
    UUID id,
    String name,
    ServiceCategory category,
    List<String> requiredFields,
    BigDecimal minAmount,
    BigDecimal maxAmount,
    boolean active
) {}
