package com.paylink.backend.features.billercatalog.api.dto;

import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record SaveServiceRequest(UUID id, @NotBlank String name, @NotNull ServiceCategory category,
                                @NotNull List<@NotBlank String> requiredFields,
                                @NotNull @DecimalMin("0.00") BigDecimal minAmount,
                                @NotNull @DecimalMin("0.00") BigDecimal maxAmount, boolean active,
                                @NotBlank String reason) {}
