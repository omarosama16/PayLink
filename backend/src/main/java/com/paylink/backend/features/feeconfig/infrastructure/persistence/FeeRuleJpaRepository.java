package com.paylink.backend.features.feeconfig.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeeRuleJpaRepository extends JpaRepository<FeeRuleEntity, UUID> {
    List<FeeRuleEntity> findAllByConfigIdAndEnabledTrue(UUID configId);
    void deleteAllByConfigId(UUID configId);
}
