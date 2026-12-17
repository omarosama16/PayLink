package com.paylink.backend.features.reconciliation.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record SettlementFile(
    UUID id,
    String billerCode,
    LocalDate settlementDate,
    List<SettlementRecord> records
) {
    public SettlementFile {
        if (id == null || billerCode == null || billerCode.isBlank() || settlementDate == null || records == null)
            throw new IllegalArgumentException("Settlement file identifiers, biller, date, and records are required");
        billerCode = billerCode.trim();
        records = List.copyOf(records);
    }
}
