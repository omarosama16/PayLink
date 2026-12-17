package com.paylink.backend.features.reconciliation.infrastructure.persistence;

import com.paylink.backend.features.reconciliation.domain.SettlementStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "settlement_records")
public class SettlementRecordEntity {
    @Id private UUID id;
    @Column(name = "settlement_file_id", nullable = false) private UUID settlementFileId;
    @Column(name = "biller_reference", nullable = false, length = 150) private String billerReference;
    @Column(name = "payment_reference", nullable = false, length = 150) private String paymentReference;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(name = "settlement_status", nullable = false, length = 20) private SettlementStatus status;
    protected SettlementRecordEntity() {}
    public SettlementRecordEntity(UUID id, UUID fileId, String billerReference, String paymentReference,
                                  BigDecimal amount, SettlementStatus status) {
        this.id = id; this.settlementFileId = fileId; this.billerReference = billerReference;
        this.paymentReference = paymentReference; this.amount = amount; this.status = status;
    }
}
