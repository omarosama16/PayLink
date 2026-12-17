package com.paylink.backend.features.billinquiry.application;

import com.paylink.backend.features.billercatalog.application.BillerCatalogService;
import com.paylink.backend.features.billercatalog.application.BillerServiceContext;
import com.paylink.backend.features.billerintegration.application.BillerAdapterFactory;
import com.paylink.backend.features.billinquiry.domain.BillInquiryQuote;
import com.paylink.backend.features.feeconfig.application.FeeCalculator;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class DefaultBillInquiryService implements BillInquiryService {
    private final BillerCatalogService catalog;
    private final BillerAdapterFactory adapters;
    private final FeeCalculator fees;

    public DefaultBillInquiryService(BillerCatalogService catalog, BillerAdapterFactory adapters, FeeCalculator fees) {
        this.catalog = catalog; this.adapters = adapters; this.fees = fees;
    }

    @Override
    public BillInquiryQuote inquire(UUID serviceId, String accountReference, Map<String, String> fields) {
        if (serviceId == null || accountReference == null || accountReference.isBlank())
            throw new IllegalArgumentException("Service ID and account reference are required");
        BillerServiceContext context = catalog.getPaymentContext(serviceId);
        var result = adapters.getAdapter(context.biller()).inquireBill(context.service(), accountReference.trim(), fields);
        var fee = fees.calculateFee(result.amount(), context.biller(), context.service());
        return new BillInquiryQuote(result.billReference(), result.customerName(), result.amount(), fee,
            result.amount().add(fee), result.details());
    }
}
