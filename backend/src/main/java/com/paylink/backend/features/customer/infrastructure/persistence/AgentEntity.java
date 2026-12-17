package com.paylink.backend.features.customer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "agents")
public class AgentEntity {
    @Id @Column(name = "customer_id") private UUID customerId;
    @Column(name = "terminal_id", nullable = false, unique = true, length = 100) private String terminalId;
    @Column(nullable = false) private boolean active;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected AgentEntity() {}
    public AgentEntity(UUID customerId, String terminalId, boolean active, Instant createdAt) {
        this.customerId = customerId; this.terminalId = terminalId; this.active = active; this.createdAt = createdAt;
    }
    public UUID getCustomerId() { return customerId; }
    public String getTerminalId() { return terminalId; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
