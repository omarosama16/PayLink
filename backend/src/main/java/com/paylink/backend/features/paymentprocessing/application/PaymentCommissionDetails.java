package com.paylink.backend.features.paymentprocessing.application;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.math.BigDecimal;
import java.util.UUID;

/** Read-only payment facts exposed to the commission use case. */
public record PaymentCommissionDetails(UUID paymentId, String reference, PaymentState state,
                                       BigDecimal fee, UUID agentCustomerId) {}
