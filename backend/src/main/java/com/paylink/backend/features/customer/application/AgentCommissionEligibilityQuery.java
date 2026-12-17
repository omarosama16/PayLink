package com.paylink.backend.features.customer.application;

import java.util.UUID;

/** Customer-owned read contract for determining whether an agent may earn commission. */
public interface AgentCommissionEligibilityQuery {
    boolean isActiveAgent(UUID customerId);
}
