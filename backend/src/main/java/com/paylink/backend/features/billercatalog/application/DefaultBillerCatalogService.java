package com.paylink.backend.features.billercatalog.application;

import com.paylink.backend.features.audit.application.AuditRecorder;
import com.paylink.backend.features.audit.domain.AuditLog;
import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.billercatalog.infrastructure.persistence.BillerEntity;
import com.paylink.backend.features.billercatalog.infrastructure.persistence.BillerJpaRepository;
import com.paylink.backend.features.billercatalog.infrastructure.persistence.ServiceEntity;
import com.paylink.backend.features.billercatalog.infrastructure.persistence.ServiceJpaRepository;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultBillerCatalogService implements BillerCatalogService {
    private final BillerJpaRepository billers;
    private final ServiceJpaRepository services;
    private final AuditRecorder audit;

    public DefaultBillerCatalogService(BillerJpaRepository billers, ServiceJpaRepository services, AuditRecorder audit) {
        this.billers = billers; this.services = services; this.audit = audit;
    }

    @Override @Transactional(readOnly = true)
    public BillerServiceContext getPaymentContext(UUID serviceId) {
        ServiceEntity service = services.findById(serviceId)
            .orElseThrow(() -> new ResourceNotFoundException("Service not found: " + serviceId));
        if (!service.isActive()) throw new IllegalStateException("Service is disabled");
        BillerEntity biller = requireActiveBiller(service.getBillerId());
        return new BillerServiceContext(toDomain(biller), toDomain(service));
    }

    @Override @Transactional(readOnly = true)
    public List<Biller> listActiveBillers() { return billers.findAllByActiveTrueOrderByNameAsc().stream().map(this::toDomain).toList(); }

    @Override @Transactional(readOnly = true)
    public Biller getBiller(String code) {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Biller code is required");
        return billers.findByCodeIgnoreCaseAndActiveTrue(code.trim()).map(this::toDomain)
            .orElseThrow(() -> new ResourceNotFoundException("Active biller not found: " + code));
    }

    @Override @Transactional(readOnly = true)
    public List<BillerService> getServices(UUID billerId) {
        requireActiveBiller(billerId);
        return services.findAllByBillerIdAndActiveTrueOrderByNameAsc(billerId).stream().map(this::toDomain).toList();
    }

    @Override @Transactional
    public Biller saveBiller(Biller biller, UUID adminId, String reason) {
        requireAdmin(adminId, reason);
        if (biller == null || blank(biller.code()) || blank(biller.name()) || blank(biller.protocol()))
            throw new IllegalArgumentException("Biller code, name, and protocol are required");
        UUID id = biller.id() == null ? UUID.randomUUID() : biller.id();
        BillerEntity row = billers.findById(id).orElseGet(() -> new BillerEntity(id, biller.code().trim(),
            biller.name().trim(), biller.protocol().trim(), biller.active(), Instant.now()));
        row.update(new BillerEntity(id, biller.code().trim(), biller.name().trim(), biller.protocol().trim(),
            biller.active(), row.getCreatedAt()));
        BillerEntity saved = billers.save(row);
        record(adminId, "BILLER_SAVED", "Biller", id, reason);
        return toDomain(saved);
    }

    @Override @Transactional
    public void disableBiller(UUID billerId, UUID adminId, String reason) {
        requireAdmin(adminId, reason);
        BillerEntity biller = billers.findById(billerId).orElseThrow(() -> new ResourceNotFoundException("Biller not found: " + billerId));
        biller.disable();
        record(adminId, "BILLER_DISABLED", "Biller", billerId, reason);
    }

    @Override @Transactional
    public BillerService saveService(UUID billerId, BillerService service, UUID adminId, String reason) {
        requireAdmin(adminId, reason);
        requireActiveBiller(billerId);
        if (service == null || blank(service.name()) || service.category() == null || service.requiredFields() == null
            || service.minAmount() == null || service.maxAmount() == null || service.minAmount().signum() < 0
            || service.maxAmount().compareTo(service.minAmount()) < 0)
            throw new IllegalArgumentException("Service fields and valid amount bounds are required");
        UUID id = service.id() == null ? UUID.randomUUID() : service.id();
        ServiceEntity row = services.findById(id).orElseGet(() -> new ServiceEntity(id, billerId, service.name().trim(),
            service.category(), service.requiredFields(), service.minAmount(), service.maxAmount(), service.active()));
        row.update(new ServiceEntity(id, billerId, service.name().trim(), service.category(), service.requiredFields(),
            service.minAmount(), service.maxAmount(), service.active()));
        ServiceEntity saved = services.save(row);
        record(adminId, "BILLER_SERVICE_SAVED", "BillerService", id, reason);
        return toDomain(saved);
    }

    @Override @Transactional
    public void disableService(UUID serviceId, UUID adminId, String reason) {
        requireAdmin(adminId, reason);
        ServiceEntity service = services.findById(serviceId).orElseThrow(() -> new ResourceNotFoundException("Service not found: " + serviceId));
        service.disable();
        record(adminId, "BILLER_SERVICE_DISABLED", "BillerService", serviceId, reason);
    }

    private BillerEntity requireActiveBiller(UUID id) {
        BillerEntity biller = billers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Biller not found: " + id));
        if (!biller.isActive()) throw new IllegalStateException("Biller is disabled");
        return biller;
    }
    private Biller toDomain(BillerEntity row) { return new Biller(row.getId(), row.getCode(), row.getName(), row.getProtocol(), row.isActive()); }
    private BillerService toDomain(ServiceEntity row) { return new BillerService(row.getId(), row.getName(), row.getCategory(), row.getRequiredFields(), row.getMinAmount(), row.getMaxAmount(), row.isActive()); }
    private void requireAdmin(UUID actor, String reason) { if (actor == null || blank(reason)) throw new IllegalArgumentException("Admin ID and reason are required"); }
    private void record(UUID actor, String action, String target, UUID id, String reason) {
        audit.record(new AuditLog(UUID.randomUUID(), actor, "ADMIN", action, target, id, reason.trim(), Instant.now()));
    }
    private boolean blank(String value) { return value == null || value.isBlank(); }
}
