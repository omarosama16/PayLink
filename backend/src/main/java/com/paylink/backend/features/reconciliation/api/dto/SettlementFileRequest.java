package com.paylink.backend.features.reconciliation.api.dto;

import com.paylink.backend.features.reconciliation.domain.SettlementStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SettlementFileRequest(@NotBlank String billerCode, @NotNull LocalDate settlementDate,
                                    @NotNull List<@Valid Record> records) {
    public record Record(@NotBlank String billerReference, @NotBlank String paymentReference,
                         @NotNull @DecimalMin("0.00") BigDecimal amount, @NotNull SettlementStatus settlementStatus) {}
}
