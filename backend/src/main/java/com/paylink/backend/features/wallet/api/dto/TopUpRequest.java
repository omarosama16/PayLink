package com.paylink.backend.features.wallet.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record TopUpRequest(@NotNull @DecimalMin("0.01") BigDecimal amount,
                           @NotBlank String reference,
                           String method) {
    public TopUpRequest(BigDecimal amount, String reference) {
        this(amount, reference, "CARD");
    }
}
