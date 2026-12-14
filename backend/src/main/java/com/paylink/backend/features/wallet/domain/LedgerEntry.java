package com.paylink.backend.features.wallet.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntry(
    UUID id,
    LedgerEntryType type,
    BigDecimal amount,
    String reference,
    Instant createdAt
) {}
