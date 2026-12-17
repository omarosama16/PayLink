package com.paylink.backend.features.reconciliation.application;

import com.paylink.backend.features.reconciliation.domain.ReconciliationReport;
import com.paylink.backend.features.reconciliation.domain.SettlementFile;

public interface ReconciliationService {
    ReconciliationReport reconcile(SettlementFile settlementFile);
}
