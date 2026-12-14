package com.paylink.backend.features.reconciliation.application;

import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.reconciliation.domain.ReconciliationReport;
import com.paylink.backend.features.reconciliation.domain.SettlementFile;
import java.util.List;

public interface ReconciliationService {
    /** TODO: Match settlement rows to payments and report discrepancies without auto-refunding Unknown payments. */
    ReconciliationReport reconcile(List<Payment> payments, SettlementFile settlementFile);
}
