package com.paylink.backend.features.customer.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentJpaRepository extends JpaRepository<AgentEntity, UUID> {
    Optional<AgentEntity> findByTerminalIdAndActiveTrue(String terminalId);
    Optional<AgentEntity> findByCustomerId(UUID customerId);
}
