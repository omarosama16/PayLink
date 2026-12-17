package com.paylink.backend.features.reconciliation.api;

import com.paylink.backend.features.reconciliation.api.dto.ReconciliationReportResponse;
import com.paylink.backend.features.reconciliation.api.dto.SettlementFileRequest;
import com.paylink.backend.features.reconciliation.application.ReconciliationService;
import com.paylink.backend.features.reconciliation.domain.SettlementFile;
import com.paylink.backend.features.reconciliation.domain.SettlementRecord;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/reconciliation")
public class ReconciliationController {
    private final ReconciliationService reconciliation;
    public ReconciliationController(ReconciliationService reconciliation) { this.reconciliation = reconciliation; }

    @PostMapping("/settlement-files")
    @PreAuthorize("hasRole('ADMIN')")
    public ReconciliationReportResponse reconcile(@Valid @RequestBody SettlementFileRequest request) {
        var file = new SettlementFile(UUID.randomUUID(), request.billerCode(), request.settlementDate(),
            request.records().stream().map(item -> new SettlementRecord(item.billerReference(), item.paymentReference(),
                item.amount(), item.settlementStatus())).toList());
        return ReconciliationReportResponse.from(reconciliation.reconcile(file));
    }
}
