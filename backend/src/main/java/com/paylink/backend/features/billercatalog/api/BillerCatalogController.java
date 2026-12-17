package com.paylink.backend.features.billercatalog.api;

import com.paylink.backend.features.billercatalog.api.dto.CatalogResponse;
import com.paylink.backend.features.billercatalog.api.dto.SaveBillerRequest;
import com.paylink.backend.features.billercatalog.api.dto.SaveServiceRequest;
import com.paylink.backend.features.billercatalog.application.BillerCatalogService;
import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import com.paylink.backend.shared.security.ActorIdentity;

@RestController
@RequestMapping("/api/billers")
public class BillerCatalogController {
    private final BillerCatalogService catalog;
    public BillerCatalogController(BillerCatalogService catalog) { this.catalog = catalog; }

    @GetMapping
    public List<CatalogResponse.BillerItem> list() { return catalog.listActiveBillers().stream().map(CatalogResponse.BillerItem::from).toList(); }

    @GetMapping("/{code}/services")
    public List<CatalogResponse.ServiceItem> services(@PathVariable String code) {
        return catalog.getServices(catalog.getBiller(code).id()).stream().map(CatalogResponse.ServiceItem::from).toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public CatalogResponse.BillerItem create(@Valid @RequestBody SaveBillerRequest request, Authentication authentication) {
        return CatalogResponse.BillerItem.from(catalog.saveBiller(toBiller(request), ActorIdentity.id(authentication), request.reason()));
    }

    @PutMapping("/{billerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public CatalogResponse.BillerItem update(@PathVariable UUID billerId, @Valid @RequestBody SaveBillerRequest request,
                                             Authentication authentication) {
        return CatalogResponse.BillerItem.from(catalog.saveBiller(new Biller(billerId, request.code(), request.name(),
            request.protocol(), request.active()), ActorIdentity.id(authentication), request.reason()));
    }

    @DeleteMapping("/{billerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public void disable(@PathVariable UUID billerId, @Valid @RequestBody SaveBillerRequest request, Authentication authentication) {
        catalog.disableBiller(billerId, ActorIdentity.id(authentication), request.reason());
    }

    @PostMapping("/{billerId}/services")
    @PreAuthorize("hasRole('ADMIN')")
    public CatalogResponse.ServiceItem createService(@PathVariable UUID billerId, @Valid @RequestBody SaveServiceRequest request,
                                                     Authentication authentication) {
        return CatalogResponse.ServiceItem.from(catalog.saveService(billerId, toService(request), ActorIdentity.id(authentication), request.reason()));
    }

    @PutMapping("/{billerId}/services/{serviceId}")
    @PreAuthorize("hasRole('ADMIN')")
    public CatalogResponse.ServiceItem updateService(@PathVariable UUID billerId, @PathVariable UUID serviceId,
                                                       @Valid @RequestBody SaveServiceRequest request, Authentication authentication) {
        BillerService service = new BillerService(serviceId, request.name(), request.category(), request.requiredFields(),
            request.minAmount(), request.maxAmount(), request.active());
        return CatalogResponse.ServiceItem.from(catalog.saveService(billerId, service, ActorIdentity.id(authentication), request.reason()));
    }

    @DeleteMapping("/{billerId}/services/{serviceId}")
    @PreAuthorize("hasRole('ADMIN')")
    public void disableService(@PathVariable UUID serviceId, @Valid @RequestBody SaveServiceRequest request, Authentication authentication) {
        catalog.disableService(serviceId, ActorIdentity.id(authentication), request.reason());
    }

    private Biller toBiller(SaveBillerRequest request) { return new Biller(request.id(), request.code(), request.name(), request.protocol(), request.active()); }
    private BillerService toService(SaveServiceRequest request) {
        return new BillerService(request.id(), request.name(), request.category(), request.requiredFields(),
            request.minAmount(), request.maxAmount(), request.active());
    }
}
