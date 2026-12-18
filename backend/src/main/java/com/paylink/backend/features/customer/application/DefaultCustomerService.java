package com.paylink.backend.features.customer.application;

import com.paylink.backend.features.audit.application.AuditRecorder;
import com.paylink.backend.features.audit.domain.AuditLog;
import com.paylink.backend.features.customer.domain.Agent;
import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.customer.domain.CustomerRepository;
import com.paylink.backend.features.wallet.application.WalletService;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class DefaultCustomerService implements CustomerService {
    private final CustomerRepository customers;
    private final WalletService wallets;
    private final AuditRecorder audit;
    private final PasswordEncoder passwordEncoder;

    public DefaultCustomerService(CustomerRepository customers, WalletService wallets, AuditRecorder audit,
                                  PasswordEncoder passwordEncoder) {
        this.customers = customers; this.wallets = wallets; this.audit = audit; this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public Customer register(String name, String phone, String password) {
        Customer customer = Customer.register(name, phone);
        ensurePhoneAvailable(customer.getPhone());
        Customer saved = customers.saveWithPassword(customer, passwordEncoder.encode(password));
        wallets.provisionWallet(saved.getId());
        return saved;
    }

    @Override
    @Transactional
    public Agent registerAgent(String name, String phone, String terminalId, String password) {
        Agent agent = Agent.register(name, phone, terminalId);
        ensurePhoneAvailable(agent.getPhone());
        Agent saved = Agent.reconstitute(customers.saveWithPassword(agent, passwordEncoder.encode(password)),
            agent.getTerminalId(), agent.isActive());
        wallets.provisionWallet(saved.getId());
        audit.record(new AuditLog(UUID.randomUUID(), saved.getId(), "AGENT", "AGENT_REGISTERED", "Agent",
            saved.getId(), "Agent registered with terminal " + saved.getTerminalId(), Instant.now()));
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Agent getAgentByTerminalId(String terminalId) {
        if (terminalId == null || terminalId.isBlank()) throw new IllegalArgumentException("Terminal ID is required");
        return customers.findAgentByTerminalId(terminalId.trim())
            .orElseThrow(() -> new ResourceNotFoundException("Active agent not found for terminal " + terminalId));
    }

    @Override
    @Transactional(readOnly = true)
    public Agent getAgentByCustomerId(UUID customerId) {
        if (customerId == null) throw new IllegalArgumentException("Customer ID is required");
        return customers.findAgentByCustomerId(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Agent profile not found: " + customerId));
    }

    @Override
    @Transactional
    public Customer upgradeToVerified(UUID customerId, UUID adminId, String reason) {
        Customer customer = requireCustomer(customerId);
        customer.upgradeToVerified();
        Customer saved = customers.save(customer);
        recordAdminAction(adminId, "ADMIN", "CUSTOMER_VERIFIED", customerId, reason);
        return saved;
    }

    @Override
    @Transactional
    public Customer block(UUID customerId, UUID adminId, String actorRole, String reason, Instant blockedUntil) {
        requireReason(reason);
        Customer customer = requireCustomer(customerId);
        customer.blockUntil(blockedUntil);
        Customer saved = customers.save(customer);
        recordAdminAction(adminId, actorRole, "CUSTOMER_BLOCKED", customerId, reason);
        return saved;
    }

    @Override
    @Transactional
    public Customer blockForVelocity(UUID customerId, Instant blockedUntil) {
        Customer customer = requireCustomer(customerId);
        customer.blockUntil(blockedUntil);
        Customer saved = customers.save(customer);
        audit.record(new AuditLog(UUID.randomUUID(), null, "SYSTEM", "VELOCITY_BLOCK_APPLIED", "Customer",
            customerId, "Blocked after exceeding the configured payment velocity limit", Instant.now()));
        return saved;
    }

    @Override
    @Transactional
    public Customer unblock(UUID customerId, UUID adminId, String actorRole, String reason) {
        requireReason(reason);
        Customer customer = requireCustomer(customerId);
        customer.unblock();
        Customer saved = customers.save(customer);
        recordAdminAction(adminId, actorRole, "CUSTOMER_UNBLOCKED", customerId, reason);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Customer getCustomer(UUID customerId) { return requireCustomer(customerId); }

    @Override
    @Transactional(readOnly = true)
    public Customer getCustomerByPhone(String phone) {
        if (phone == null || phone.isBlank()) throw new IllegalArgumentException("Phone number is required");
        String normalized = phone.trim();
        return customers.findByPhone(normalized)
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found for phone: " + normalized));
    }

    private Customer requireCustomer(UUID id) {
        if (id == null) throw new IllegalArgumentException("Customer ID is required");
        return customers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + id));
    }

    private void ensurePhoneAvailable(String phone) {
        if (customers.findByPhone(phone).isPresent()) throw new IllegalArgumentException("Phone number is already registered");
    }

    private void recordAdminAction(UUID actorId, String actorRole, String action, UUID customerId, String reason) {
        requireReason(reason);
        if (actorId == null) throw new IllegalArgumentException("Admin or support ID is required");
        audit.record(new AuditLog(UUID.randomUUID(), actorId, actorRole, action, "Customer", customerId,
            reason.trim(), Instant.now()));
    }

    private void requireReason(String reason) {
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Action reason is required");
    }
}
