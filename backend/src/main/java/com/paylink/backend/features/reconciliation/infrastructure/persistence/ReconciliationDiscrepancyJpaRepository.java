package com.paylink.backend.features.reconciliation.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciliationDiscrepancyJpaRepository extends JpaRepository<ReconciliationDiscrepancyEntity, UUID> {}
