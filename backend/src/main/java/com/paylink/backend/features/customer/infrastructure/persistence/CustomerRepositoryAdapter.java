package com.paylink.backend.features.customer.infrastructure.persistence;

import com.paylink.backend.features.customer.domain.Agent;
import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.customer.domain.CustomerRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class CustomerRepositoryAdapter implements CustomerRepository {
    private final CustomerJpaRepository customers;
    private final AgentJpaRepository agents;

    public CustomerRepositoryAdapter(CustomerJpaRepository customers, AgentJpaRepository agents) {
        this.customers = customers; this.agents = agents;
    }

    @Override public Optional<Customer> findByPhone(String phone) { return customers.findByPhone(phone).map(this::toDomain); }
    @Override public Optional<Customer> findById(UUID id) { return customers.findById(id).map(this::toDomain); }

    @Override
    public Optional<Agent> findAgentByTerminalId(String terminalId) {
        return agents.findByTerminalIdAndActiveTrue(terminalId).flatMap(agent -> customers.findById(agent.getCustomerId())
            .map(customer -> Agent.reconstitute(toDomain(customer), agent.getTerminalId(), agent.isActive())));
    }

    @Override
    public Optional<Agent> findAgentByCustomerId(UUID customerId) {
        return agents.findByCustomerId(customerId).flatMap(agent -> customers.findById(customerId)
            .map(customer -> Agent.reconstitute(toDomain(customer), agent.getTerminalId(), agent.isActive())));
    }

    @Override
    @Transactional
    public Customer save(Customer customer) {
        var row = customers.findById(customer.getId()).orElseGet(() -> new CustomerEntity(customer.getId(),
            customer.getName(), customer.getPhone(), customer.getVerificationLevel(), customer.isBlocked(),
            customer.getBlockedUntil(), Instant.now()));
        row.update(new CustomerEntity(customer.getId(), customer.getName(), customer.getPhone(),
            customer.getVerificationLevel(), customer.isBlocked(), customer.getBlockedUntil(), row.getCreatedAt()));
        CustomerEntity saved = customers.save(row);
        if (customer instanceof Agent agent) agents.save(new AgentEntity(saved.getId(), agent.getTerminalId(), agent.isActive(), Instant.now()));
        return toDomain(saved);
    }

    @Override
    @Transactional
    public Customer saveWithPassword(Customer customer, String passwordHash) {
        CustomerEntity row = new CustomerEntity(customer.getId(), customer.getName(), customer.getPhone(),
            customer.getVerificationLevel(), customer.isBlocked(), customer.getBlockedUntil(), Instant.now());
        row.setPasswordHash(passwordHash);
        CustomerEntity saved = customers.save(row);
        if (customer instanceof Agent agent)
            agents.save(new AgentEntity(saved.getId(), agent.getTerminalId(), agent.isActive(), Instant.now()));
        return toDomain(saved);
    }

    private Customer toDomain(CustomerEntity row) {
        return Customer.reconstitute(row.getId(), row.getName(), row.getPhone(), row.getVerificationLevel(),
            row.isBlocked(), row.getBlockedUntil());
    }
}
