package com.paylink.backend.features.billercatalog.application;

import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import java.util.List;
import java.util.UUID;

public interface BillerCatalogService {
    List<Biller> listActiveBillers();
    Biller getBiller(String code);
    List<BillerService> getServices(UUID billerId);
    BillerService getActiveService(UUID serviceId);
    Biller saveBiller(Biller biller);
    void disableBiller(UUID billerId);
    BillerService saveService(UUID billerId, BillerService service);
    void disableService(UUID serviceId);
}
