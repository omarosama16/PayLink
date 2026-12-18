package com.paylink.backend.shared.security;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffAccountJpaRepository extends JpaRepository<StaffAccountEntity, String> {
    Optional<StaffAccountEntity> findByUsernameIgnoreCaseAndActiveTrue(String username);
}
