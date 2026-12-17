package com.paylink.backend.features.reconciliation.infrastructure.persistence;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.reconciliation.domain.ReconciliationDiscrepancy;
import com.paylink.backend.features.reconciliation.domain.SettlementStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_discrepancies")
public class ReconciliationDiscrepancyEntity {
    @Id private UUID id;
    @Column(name = "report_id", nullable = false) private UUID reportId;
    @Column(name = "payment_id") private UUID paymentId;
    @Column(name = "payment_reference", nullable = false, length = 150) private String paymentReference;
    @Column(name = "settlement_reference", nullable = false, length = 150) private String settlementReference;
    @Enumerated(EnumType.STRING) @Column(name = "paylink_state", nullable = false, length = 30) private PaymentState payLinkState;
    @Enumerated(EnumType.STRING) @Column(name = "settlement_state", nullable = false, length = 20) private SettlementStatus settlementState;
    @Column(nullable = false, length = 500) private String description;
    protected ReconciliationDiscrepancyEntity() {}
    public ReconciliationDiscrepancyEntity(UUID id, UUID reportId, UUID paymentId, ReconciliationDiscrepancy row) {
        this.id = id; this.reportId = reportId; this.paymentId = paymentId;
        this.paymentReference = row.paymentReference(); this.settlementReference = row.settlementReference();
        this.payLinkState = row.payLinkState(); this.settlementState = row.settlementState(); this.description = row.description();
    }
}
