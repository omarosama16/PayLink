package com.paylink.backend.features.wallet.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WalletJpaRepository extends JpaRepository<WalletEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WalletEntity w where w.customerId = :customerId")
    Optional<WalletEntity> findByCustomerIdForUpdate(@Param("customerId") UUID customerId);
    Optional<WalletEntity> findByCustomerId(UUID customerId);
}
