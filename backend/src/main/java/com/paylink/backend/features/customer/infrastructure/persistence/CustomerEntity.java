package com.paylink.backend.features.customer.infrastructure.persistence;

import com.paylink.backend.features.customer.domain.VerificationLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customers")
@Getter
@Setter
public class CustomerEntity {
    @Id private UUID id;
    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false, unique = true, length = 30) private String phone;
    @Column(name = "password_hash", length = 100) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(name = "verification_level", nullable = false, length = 20)
    private VerificationLevel verificationLevel;
    @Column(nullable = false) private boolean blocked;
    @Column(name = "blocked_until") private Instant blockedUntil;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected CustomerEntity() {}

    public CustomerEntity(UUID id, String name, String phone, VerificationLevel verificationLevel,
                         boolean blocked, Instant blockedUntil, Instant createdAt) {
        this.id = id; this.name = name; this.phone = phone; this.verificationLevel = verificationLevel;
        this.blocked = blocked; this.blockedUntil = blockedUntil; this.createdAt = createdAt;
    }

    public void update(CustomerEntity customer) {
        name = customer.name; phone = customer.phone; verificationLevel = customer.verificationLevel;
        blocked = customer.blocked; blockedUntil = customer.blockedUntil;
    }
}
