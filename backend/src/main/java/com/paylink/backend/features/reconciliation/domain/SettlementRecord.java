package com.paylink.backend.features.reconciliation.domain;

import java.math.BigDecimal;

public record SettlementRecord(
    String billerReference,
    String paymentReference,
    BigDecimal amount,
    SettlementStatus settlementStatus
) {}
