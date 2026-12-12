package com.paylink.backend.features.reconciliation.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record SettlementFile(
    UUID id,
    String billerCode,
    LocalDate settlementDate,
    List<SettlementRecord> records
) {}
