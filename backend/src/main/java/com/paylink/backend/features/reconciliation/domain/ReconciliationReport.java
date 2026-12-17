package com.paylink.backend.features.reconciliation.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReconciliationReport(
    UUID id,
    Instant generatedAt,
    int matchedCount,
    int unmatchedCount,
    int discrepancyCount,
    List<ReconciliationDiscrepancy> discrepancies
) {
    public ReconciliationReport { discrepancies = List.copyOf(discrepancies); }
}
