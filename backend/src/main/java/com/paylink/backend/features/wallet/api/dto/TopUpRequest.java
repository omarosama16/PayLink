package com.paylink.backend.features.wallet.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.Locale;

public record TopUpRequest(@NotNull @DecimalMin("0.01") BigDecimal amount,
                           @NotBlank String reference,
                           @NotNull @Pattern(regexp = "CARD|CASH") String method,
                           boolean simulateFailure) {
    public TopUpRequest {
        method = method == null ? "CARD" : method.trim().toUpperCase(Locale.ROOT);
    }

    public TopUpRequest(BigDecimal amount, String reference) {
        this(amount, reference, "CARD", false);
    }

    public TopUpRequest(BigDecimal amount, String reference, String method) {
        this(amount, reference, method, false);
    }
}
