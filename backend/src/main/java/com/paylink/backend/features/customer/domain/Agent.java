package com.paylink.backend.features.customer.domain;

import java.util.UUID;

public class Agent extends Customer {
    private String terminalId;
    private boolean active;

    public String getTerminalId() { return terminalId; }
    public boolean isActive() { return active; }

    public static Agent reconstitute(Customer customer, String terminalId, boolean active) {
        if (customer == null || terminalId == null || terminalId.isBlank())
            throw new IllegalArgumentException("Customer and terminal ID are required");
        Agent agent = new Agent();
        agent.id = customer.getId();
        agent.name = customer.getName();
        agent.phone = customer.getPhone();
        agent.verificationLevel = customer.getVerificationLevel();
        agent.blocked = customer.isBlocked();
        agent.blockedUntil = customer.getBlockedUntil();
        agent.terminalId = terminalId.trim();
        agent.active = active;
        return agent;
    }

    public static Agent register(String name, String phone, String terminalId) {
        if (terminalId == null || terminalId.isBlank()) throw new IllegalArgumentException("Terminal ID is required");
        Agent agent = new Agent();
        Customer customer = Customer.register(name, phone);
        agent.id = customer.getId();
        agent.name = customer.getName();
        agent.phone = customer.getPhone();
        agent.verificationLevel = customer.getVerificationLevel();
        agent.terminalId = terminalId.trim();
        agent.active = true;
        return agent;
    }

}
