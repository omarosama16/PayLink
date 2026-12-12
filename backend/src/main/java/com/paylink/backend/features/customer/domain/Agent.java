package com.paylink.backend.features.customer.domain;

public class Agent extends Customer {
    private String terminalId;
    private boolean active;

    public String getTerminalId() { return terminalId; }
    public boolean isActive() { return active; }
}
