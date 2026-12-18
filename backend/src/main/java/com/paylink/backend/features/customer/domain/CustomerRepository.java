package com.paylink.backend.features.customer.domain;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository {
    /** TODO: Find a customer by normalized phone number for registration uniqueness. */
    Optional<Customer> findByPhone(String normalizedPhone);

    /** Find a customer by identifier. */
    Optional<Customer> findById(UUID customerId);

    Optional<Agent> findAgentByTerminalId(String terminalId);
    Optional<Agent> findAgentByCustomerId(UUID customerId);

    /** TODO: Persist the customer and return its stored representation. */
    Customer save(Customer customer);

    Customer saveWithPassword(Customer customer, String passwordHash);
}
