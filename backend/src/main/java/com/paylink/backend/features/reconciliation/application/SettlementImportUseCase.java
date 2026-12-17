package com.paylink.backend.features.reconciliation.application;

import com.paylink.backend.features.reconciliation.domain.ReconciliationReport;
import java.io.InputStream;
import java.time.LocalDate;

public interface SettlementImportUseCase {
    ReconciliationReport importCsv(String billerCode, LocalDate settlementDate, InputStream input);
}
