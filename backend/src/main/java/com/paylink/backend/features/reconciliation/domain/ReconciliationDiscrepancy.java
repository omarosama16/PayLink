package com.paylink.backend.features.reconciliation.domain;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.util.UUID;

public record ReconciliationDiscrepancy(
    UUID id,
    String paymentReference,
    String settlementReference,
    PaymentState payLinkState,
    SettlementStatus settlementState,
    String description
) {}
