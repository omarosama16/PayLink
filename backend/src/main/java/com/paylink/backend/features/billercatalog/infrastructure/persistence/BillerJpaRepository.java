package com.paylink.backend.features.billercatalog.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface BillerJpaRepository extends JpaRepository<BillerEntity,UUID>{ Optional<BillerEntity> findByCode(String code); List<BillerEntity> findByActiveTrueOrderByNameAsc(); }
