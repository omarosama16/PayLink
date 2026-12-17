package com.paylink.backend.features.billercatalog.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "billers")
@Getter
public class BillerEntity {
    @Id private UUID id;
    @Column(nullable = false, unique = true, length = 50) private String code;
    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false, length = 50) private String protocol;
    @Column(nullable = false) private boolean active;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected BillerEntity() {}
    public BillerEntity(UUID id, String code, String name, String protocol, boolean active, Instant createdAt) {
        this.id = id; this.code = code; this.name = name; this.protocol = protocol; this.active = active; this.createdAt = createdAt;
    }
    public void update(BillerEntity value) { code = value.code; name = value.name; protocol = value.protocol; active = value.active; }
    public void disable() { active = false; }
}
