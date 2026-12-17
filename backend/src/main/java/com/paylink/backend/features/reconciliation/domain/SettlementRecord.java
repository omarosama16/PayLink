package com.paylink.backend.features.reconciliation.domain;

import java.math.BigDecimal;

public record SettlementRecord(
    String billerReference,
    String paymentReference,
    BigDecimal amount,
    SettlementStatus settlementStatus
) {
    public SettlementRecord {
        if (billerReference == null || billerReference.isBlank() || paymentReference == null || paymentReference.isBlank()
            || amount == null || amount.signum() < 0 || settlementStatus == null)
            throw new IllegalArgumentException("Settlement records require references, a non-negative amount, and status");
    }
}
