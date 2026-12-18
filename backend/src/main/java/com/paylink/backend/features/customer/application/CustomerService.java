package com.paylink.backend.features.customer.application;

import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.customer.domain.Agent;
import java.time.Instant;
import java.util.UUID;

public interface CustomerService {
    /** TODO: Register a BASIC customer and create the empty wallet atomically; reject duplicate phone numbers. */
    Customer register(String name, String phone, String password);

    Agent registerAgent(String name, String phone, String terminalId, String password);

    Agent getAgentByTerminalId(String terminalId);
    default Agent getAgentByCustomerId(UUID customerId) {
        throw new UnsupportedOperationException("Agent profile lookup is not implemented");
    }

    Customer blockForVelocity(UUID customerId, Instant blockedUntil);

    /** TODO: Upgrade the customer's verification level and apply the configured verified limit. */
    Customer upgradeToVerified(UUID customerId, UUID adminId, String reason);

    /** TODO: Block the customer until the requested expiry and retain the support actor/reason for audit. */
    Customer block(UUID customerId, UUID adminId, String actorRole, String reason, Instant blockedUntil);

    /** TODO: Remove a support or velocity block and record the actor/reason. */
    Customer unblock(UUID customerId, UUID adminId, String actorRole, String reason);

    /** Load a customer by identifier or raise the standard not-found exception. */
    Customer getCustomer(UUID customerId);

    /** Find a customer by phone number for support lookup. */
    default Customer getCustomerByPhone(String phone) {
        throw new UnsupportedOperationException("Phone lookup is not implemented");
    }
}
