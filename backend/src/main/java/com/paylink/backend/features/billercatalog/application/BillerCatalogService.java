package com.paylink.backend.features.billercatalog.application;

import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import java.util.List;
import java.util.UUID;

public interface BillerCatalogService {
    BillerServiceContext getPaymentContext(UUID serviceId);
    /** TODO: Return active billers only, including the fields needed for customer selection. */
    List<Biller> listActiveBillers();
    /** TODO: Find a biller by code or raise the standard not-found exception. */
    Biller getBiller(String code);
    /** TODO: Return only active services belonging to the requested active biller. */
    List<BillerService> getServices(UUID billerId);

    /** TODO: Create or update a biller and audit the admin action. */
    Biller saveBiller(Biller biller, UUID adminId, String reason);

    /** TODO: Disable a biller so it is hidden and cannot be paid. */
    void disableBiller(UUID billerId, UUID adminId, String reason);

    /** TODO: Create or update the service's required fields, amount bounds, category and active flag. */
    BillerService saveService(UUID billerId, BillerService service, UUID adminId, String reason);

    /** TODO: Disable a service so it is hidden and cannot be paid. */
    void disableService(UUID serviceId, UUID adminId, String reason);
}
