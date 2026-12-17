package com.paylink.backend.features.wallet.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

@Entity
@Table(name = "wallets")
@Getter
@Setter
public class WalletEntity {
    @Id private UUID id;
    @Column(name = "customer_id", nullable = false, unique = true) private UUID customerId;
    @Column(nullable = false, length = 3) private String currency;

    protected WalletEntity() {}
    public WalletEntity(UUID id, UUID customerId, String currency) {
        this.id = id;
        this.customerId = customerId;
        this.currency = currency;
    }
}
