package com.paylink.backend.features.reconciliation.application;

import com.paylink.backend.features.billercatalog.application.BillerCatalogService;
import com.paylink.backend.features.paymentprocessing.application.PaymentService;
import com.paylink.backend.features.paymentprocessing.application.port.ReconciliationPaymentRepository;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.reconciliation.domain.ReconciliationDiscrepancy;
import com.paylink.backend.features.reconciliation.domain.ReconciliationReport;
import com.paylink.backend.features.reconciliation.domain.SettlementFile;
import com.paylink.backend.features.reconciliation.domain.SettlementStatus;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.ReconciliationDiscrepancyEntity;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.ReconciliationDiscrepancyJpaRepository;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.ReconciliationPaymentOutcomeEntity;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.ReconciliationPaymentOutcomeJpaRepository;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.ReconciliationReportEntity;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.ReconciliationReportJpaRepository;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.SettlementFileEntity;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.SettlementFileJpaRepository;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.SettlementRecordEntity;
import com.paylink.backend.features.reconciliation.infrastructure.persistence.SettlementRecordJpaRepository;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DatabaseReconciliationService implements ReconciliationService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Africa/Cairo");
    private final BillerCatalogService catalog;
    private final ReconciliationPaymentRepository paymentRows;
    private final PaymentService payments;
    private final SettlementFileJpaRepository files;
    private final SettlementRecordJpaRepository records;
    private final ReconciliationReportJpaRepository reports;
    private final ReconciliationDiscrepancyJpaRepository discrepancies;
    private final ReconciliationPaymentOutcomeJpaRepository outcomes;

    public DatabaseReconciliationService(BillerCatalogService catalog, ReconciliationPaymentRepository paymentRows,
        PaymentService payments, SettlementFileJpaRepository files, SettlementRecordJpaRepository records,
        ReconciliationReportJpaRepository reports, ReconciliationDiscrepancyJpaRepository discrepancies) {
        this(catalog, paymentRows, payments, files, records, reports, discrepancies, null);
    }

    @Autowired
    public DatabaseReconciliationService(BillerCatalogService catalog, ReconciliationPaymentRepository paymentRows,
        PaymentService payments, SettlementFileJpaRepository files, SettlementRecordJpaRepository records,
        ReconciliationReportJpaRepository reports, ReconciliationDiscrepancyJpaRepository discrepancies,
        ReconciliationPaymentOutcomeJpaRepository outcomes) {
        this.catalog = catalog; this.paymentRows = paymentRows; this.payments = payments; this.files = files;
        this.records = records; this.reports = reports; this.discrepancies = discrepancies; this.outcomes = outcomes;
    }

    @Override
    @Transactional
    public ReconciliationReport reconcile(SettlementFile file) {
        if (file == null) throw new IllegalArgumentException("Settlement file is required");
        var biller = catalog.getBiller(file.billerCode());
        if (files.existsById(file.id())) throw new IllegalStateException("Settlement file has already been reconciled");
        files.save(new SettlementFileEntity(file.id(), biller.id(), file.settlementDate(), Instant.now()));
        records.saveAll(file.records().stream().map(row -> new SettlementRecordEntity(UUID.randomUUID(), file.id(),
            row.billerReference(), row.paymentReference(), row.amount(), row.settlementStatus())).toList());

        Instant start = file.settlementDate().atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant end = file.settlementDate().plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        List<ReconciliationDiscrepancy> issues = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int matched = 0;
        int unmatched = 0;
        for (var settlement : file.records()) {
            seen.add(settlement.paymentReference());
            var row = paymentRows.findByReference(settlement.paymentReference()).orElse(null);
            if (row == null) {
                unmatched++;
                issues.add(discrepancy(settlement.paymentReference(), settlement.billerReference(), PaymentState.Unknown,
                    settlement.settlementStatus(), "Settlement entry has no matching PayLink payment"));
                continue;
            }
            Payment payment = payments.getPayment(settlement.paymentReference());
            if (payment.getCurrentState() == PaymentState.Unknown) {
                if (settlement.settlementStatus() == SettlementStatus.PAID)
                    payments.handlePaymentCallback(payment.getReference(), PaymentState.Completed);
                else if (settlement.settlementStatus() == SettlementStatus.FAILED)
                    payments.handlePaymentCallback(payment.getReference(), PaymentState.Failed,
                        "Settlement confirmed that the biller did not process the payment");
                payment = payments.getPayment(settlement.paymentReference());
            }
            PaymentState recordedState = resolveProjectedState(payment);
            String mismatch = mismatch(payment, recordedState, settlement.settlementStatus(), settlement.amount());
            if (mismatch == null) matched++;
            else issues.add(discrepancy(payment.getReference(), settlement.billerReference(), recordedState,
                settlement.settlementStatus(), mismatch));
        }

        // A complete daily file with no row definitively resolves that biller's Unknown attempt as failed.
        for (var pending : paymentRows.findUnknownForSettlement(file.billerCode(), start, end)) {
            if (!seen.contains(pending.reference()))
                payments.handlePaymentCallback(pending.reference(), PaymentState.Failed,
                    "Payment was absent from the biller settlement file");
        }

        UUID reportId = UUID.randomUUID();
        Instant generatedAt = Instant.now();
        ReconciliationReport report = new ReconciliationReport(reportId, generatedAt, matched, unmatched, issues.size(), issues);
        reports.save(new ReconciliationReportEntity(reportId, file.id(), generatedAt, matched, unmatched, issues.size()));
        discrepancies.saveAll(issues.stream().map(issue -> new ReconciliationDiscrepancyEntity(issue.id(), reportId,
            paymentRows.findByReference(issue.paymentReference()).map(ReconciliationPaymentRepository.PaymentSnapshot::id).orElse(null), issue)).toList());
        return report;
    }

    private PaymentState resolveProjectedState(Payment payment) {
        if (outcomes == null) return payment.getCurrentState();
        Optional<ReconciliationPaymentOutcomeEntity> outcome = outcomes.findById(payment.getReference());
        if (outcome.isEmpty()) return payment.getCurrentState();
        try {
            return PaymentState.valueOf(outcome.get().getPaymentState());
        } catch (IllegalArgumentException ignored) {
            return payment.getCurrentState();
        }
    }

    private String mismatch(Payment payment, PaymentState state, SettlementStatus status, java.math.BigDecimal amount) {
        boolean stateMatches = switch (status) {
            case PAID -> state == PaymentState.Completed;
            case FAILED -> state == PaymentState.Refunded || state == PaymentState.Failed;
            case PENDING -> state == PaymentState.Unknown;
        };
        if (!stateMatches) return "Settlement status " + status + " conflicts with PayLink state " + state;
        if (status != SettlementStatus.PENDING && payment.getAmount().compareTo(amount) != 0)
            return "Settlement amount does not match the PayLink bill amount";
        return null;
    }

    private ReconciliationDiscrepancy discrepancy(String paymentReference, String settlementReference,
        PaymentState paymentState, SettlementStatus status, String description) {
        return new ReconciliationDiscrepancy(UUID.randomUUID(), paymentReference, settlementReference,
            paymentState, status, description);
    }
}
