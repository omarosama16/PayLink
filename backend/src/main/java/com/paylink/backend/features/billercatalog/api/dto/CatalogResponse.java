package com.paylink.backend.features.billercatalog.api.dto;

import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class CatalogResponse {
    private CatalogResponse() {}
    public record BillerItem(UUID id, String code, String name, String protocol, boolean active) {
        public static BillerItem from(Biller value) { return new BillerItem(value.id(), value.code(), value.name(), value.protocol(), value.active()); }
    }
    public record ServiceItem(UUID id, String name, ServiceCategory category, List<String> requiredFields,
                              BigDecimal minAmount, BigDecimal maxAmount, boolean active) {
        public static ServiceItem from(BillerService value) {
            return new ServiceItem(value.id(), value.name(), value.category(), value.requiredFields(),
                value.minAmount(), value.maxAmount(), value.active());
        }
    }
}
