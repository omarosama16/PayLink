package com.paylink.backend.features.reconciliation.api.dto;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.reconciliation.domain.ReconciliationReport;
import com.paylink.backend.features.reconciliation.domain.SettlementStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReconciliationReportResponse(UUID id, Instant generatedAt, int matchedCount,
    int unmatchedCount, int discrepancyCount, List<Discrepancy> discrepancies) {
    public record Discrepancy(UUID id, String paymentReference, String settlementReference,
                              PaymentState payLinkState, SettlementStatus settlementState, String description) {}
    public static ReconciliationReportResponse from(ReconciliationReport report) {
        return new ReconciliationReportResponse(report.id(), report.generatedAt(), report.matchedCount(),
            report.unmatchedCount(), report.discrepancyCount(), report.discrepancies().stream()
                .map(item -> new Discrepancy(item.id(), item.paymentReference(), item.settlementReference(),
                    item.payLinkState(), item.settlementState(), item.description())).toList());
    }
}
