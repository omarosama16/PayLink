package com.paylink.backend.features.customer.domain;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository {
    /** TODO: Find a customer by normalized phone number for registration uniqueness. */
    Optional<Customer> findByPhone(String normalizedPhone);

    /** TODO: Find a customer by identifier. */
    Optional<Customer> findById(UUID customerId);

    /** TODO: Persist the customer and return its stored representation. */
    Customer save(Customer customer);
}
