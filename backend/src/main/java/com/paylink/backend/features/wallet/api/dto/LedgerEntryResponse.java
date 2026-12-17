package com.paylink.backend.features.wallet.api.dto;

import com.paylink.backend.features.wallet.domain.LedgerEntry;
import com.paylink.backend.features.wallet.domain.LedgerEntryType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(UUID id, LedgerEntryType type, BigDecimal amount,
                                  String reference, Instant createdAt) {
    public static LedgerEntryResponse from(LedgerEntry entry) {
        return new LedgerEntryResponse(entry.id(), entry.type(), entry.amount(), entry.reference(), entry.createdAt());
    }
}
