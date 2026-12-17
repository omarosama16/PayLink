package com.paylink.backend.features.reconciliation.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "settlement_files")
public class SettlementFileEntity {
    @Id private UUID id;
    @Column(name = "biller_id", nullable = false) private UUID billerId;
    @Column(name = "settlement_date", nullable = false) private LocalDate settlementDate;
    @Column(name = "uploaded_at", nullable = false) private Instant uploadedAt;
    protected SettlementFileEntity() {}
    public SettlementFileEntity(UUID id, UUID billerId, LocalDate date, Instant uploadedAt) {
        this.id = id; this.billerId = billerId; this.settlementDate = date; this.uploadedAt = uploadedAt;
    }
    public UUID getId() { return id; }
    public UUID getBillerId() { return billerId; }
    public LocalDate getSettlementDate() { return settlementDate; }
    public Instant getUploadedAt() { return uploadedAt; }
}
