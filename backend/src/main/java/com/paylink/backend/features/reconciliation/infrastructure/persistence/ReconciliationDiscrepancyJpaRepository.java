package com.paylink.backend.features.reconciliation.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.UUID;
public interface ReconciliationDiscrepancyJpaRepository extends JpaRepository<ReconciliationDiscrepancyEntity,UUID>{}
