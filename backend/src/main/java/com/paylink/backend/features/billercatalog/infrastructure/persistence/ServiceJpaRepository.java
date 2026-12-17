package com.paylink.backend.features.billercatalog.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceJpaRepository extends JpaRepository<ServiceEntity, UUID> {
    List<ServiceEntity> findAllByBillerIdAndActiveTrueOrderByNameAsc(UUID billerId);
}
