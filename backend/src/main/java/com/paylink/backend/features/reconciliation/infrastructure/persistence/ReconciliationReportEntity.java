package com.paylink.backend.features.reconciliation.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_reports")
public class ReconciliationReportEntity {
    @Id private UUID id;
    @Column(name = "settlement_file_id", nullable = false) private UUID settlementFileId;
    @Column(name = "generated_at", nullable = false) private Instant generatedAt;
    @Column(name = "matched_count", nullable = false) private int matchedCount;
    @Column(name = "unmatched_count", nullable = false) private int unmatchedCount;
    @Column(name = "discrepancy_count", nullable = false) private int discrepancyCount;
    protected ReconciliationReportEntity() {}
    public ReconciliationReportEntity(UUID id, UUID fileId, Instant at, int matched, int unmatched, int discrepancies) {
        this.id = id; this.settlementFileId = fileId; this.generatedAt = at;
        this.matchedCount = matched; this.unmatchedCount = unmatched; this.discrepancyCount = discrepancies;
    }
}
