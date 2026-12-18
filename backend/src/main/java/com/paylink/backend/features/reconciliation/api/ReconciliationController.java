package com.paylink.backend.features.reconciliation.api;

import com.paylink.backend.features.reconciliation.api.dto.ReconciliationReportResponse;
import com.paylink.backend.features.reconciliation.api.dto.SettlementFileRequest;
import com.paylink.backend.features.reconciliation.application.ReconciliationService;
import com.paylink.backend.features.reconciliation.domain.SettlementFile;
import com.paylink.backend.features.reconciliation.domain.SettlementRecord;
import com.paylink.backend.features.reconciliation.domain.SettlementStatus;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

    @PostMapping(value = "/settlement-files/csv", consumes = "text/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ReconciliationReportResponse reconcileCsv(@RequestParam String billerCode,
                                                     @RequestParam LocalDate settlementDate,
                                                     @RequestBody String csvBody) {
        var records = parseCsv(csvBody);
        var file = new SettlementFile(UUID.randomUUID(), billerCode, settlementDate, records);
        return ReconciliationReportResponse.from(reconciliation.reconcile(file));
    }

    static List<SettlementRecord> parseCsv(String csvBody) {
        if (csvBody == null || csvBody.isBlank()) {
            throw new IllegalArgumentException("Settlement CSV payload is required");
        }
        List<SettlementRecord> parsed = new ArrayList<>();
        String[] lines = csvBody.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isBlank()) continue;
            if (i == 0 && line.toLowerCase().contains("paymentreference")) continue;
            String[] parts = line.split(",");
            if (parts.length < 4) {
                throw new IllegalArgumentException("Invalid CSV line " + (i + 1) + ": expected billerReference,paymentReference,amount,settlementStatus");
            }
            parsed.add(new SettlementRecord(
                parts[0].trim(),
                parts[1].trim(),
                new BigDecimal(parts[2].trim()),
                SettlementStatus.valueOf(parts[3].trim().toUpperCase())
            ));
        }
        return parsed;
    }
}
