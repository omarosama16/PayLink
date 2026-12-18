package com.paylink.backend.features.wallet.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LedgerEntryJpaRepository extends JpaRepository<LedgerEntryEntity, UUID> {
    List<LedgerEntryEntity> findAllByWalletIdOrderByCreatedAtDesc(UUID walletId);
    boolean existsByWalletIdAndReferenceAndType(UUID walletId, String reference,
                                                com.paylink.backend.features.wallet.domain.LedgerEntryType type);
}
