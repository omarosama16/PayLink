package com.paylink.backend.features.agentcommission.application;

import java.math.BigDecimal;

/** Application contract for idempotent commission accounting after payment completion. */
public interface CommissionAccountingService {
    BigDecimal creditIfEligible(String paymentReference);
}
