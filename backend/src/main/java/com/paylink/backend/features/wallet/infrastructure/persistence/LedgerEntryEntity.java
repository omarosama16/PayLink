package com.paylink.backend.features.wallet.infrastructure.persistence;

import com.paylink.backend.features.wallet.domain.LedgerEntryType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ledger_entries")
public class LedgerEntryEntity {
    @Id private UUID id;
    @Column(name = "wallet_id", nullable = false) private UUID walletId;
    @Column(name = "payment_id") private UUID paymentId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private LedgerEntryType type;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 150) private String reference;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected LedgerEntryEntity() {}
    public LedgerEntryEntity(UUID id, UUID walletId, LedgerEntryType type, BigDecimal amount, String reference, Instant createdAt) {
        this.id = id;
        this.walletId = walletId;
        this.type = type;
        this.amount = amount;
        this.reference = reference;
        this.createdAt = createdAt;
    }
    public UUID getId() { return id; }
    public UUID getWalletId() { return walletId; }
    public LedgerEntryType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getReference() { return reference; }
    public Instant getCreatedAt() { return createdAt; }
}
