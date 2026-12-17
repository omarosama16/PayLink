package com.paylink.backend.features.billercatalog.infrastructure.persistence;

import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;

@Entity
@Table(name = "services")
@Getter
public class ServiceEntity {
    @Id private UUID id;
    @Column(name = "biller_id", nullable = false) private UUID billerId;
    @Column(nullable = false, length = 150) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private ServiceCategory category;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "required_fields", nullable = false, columnDefinition = "jsonb")
    private List<String> requiredFields;
    @Column(name = "min_amount", nullable = false, precision = 19, scale = 2) private BigDecimal minAmount;
    @Column(name = "max_amount", nullable = false, precision = 19, scale = 2) private BigDecimal maxAmount;
    @Column(nullable = false) private boolean active;

    protected ServiceEntity() {}
    public ServiceEntity(UUID id, UUID billerId, String name, ServiceCategory category, List<String> requiredFields,
                         BigDecimal minAmount, BigDecimal maxAmount, boolean active) {
        this.id = id; this.billerId = billerId; this.name = name; this.category = category;
        this.requiredFields = List.copyOf(requiredFields); this.minAmount = minAmount; this.maxAmount = maxAmount; this.active = active;
    }
    public void update(ServiceEntity value) {
        billerId = value.billerId; name = value.name; category = value.category; requiredFields = value.requiredFields;
        minAmount = value.minAmount; maxAmount = value.maxAmount; active = value.active;
    }
    public void disable() { active = false; }
}
