package com.paylink.backend.features.reconciliation.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.UUID;
public interface SettlementRecordJpaRepository extends JpaRepository<SettlementRecordEntity,UUID>{}
