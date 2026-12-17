package com.paylink.backend.features.billercatalog.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillerJpaRepository extends JpaRepository<BillerEntity, UUID> {
    List<BillerEntity> findAllByActiveTrueOrderByNameAsc();
    Optional<BillerEntity> findByCodeIgnoreCaseAndActiveTrue(String code);
}
