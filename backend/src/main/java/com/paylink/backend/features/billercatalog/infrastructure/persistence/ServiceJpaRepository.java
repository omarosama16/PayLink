package com.paylink.backend.features.billercatalog.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface ServiceJpaRepository extends JpaRepository<ServiceEntity,UUID>{ List<ServiceEntity> findByBillerIdAndActiveTrueOrderByNameAsc(UUID billerId); List<ServiceEntity> findByBillerId(UUID billerId); Optional<ServiceEntity> findByIdAndBillerId(UUID id,UUID billerId); }
