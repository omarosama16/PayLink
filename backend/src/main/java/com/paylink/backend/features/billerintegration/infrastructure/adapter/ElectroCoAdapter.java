package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.billerintegration.domain.BillerAdapter;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ElectroCoAdapter extends AbstractMockBillerAdapter {
    private final ElectroCoV2RequestFactory requests;

    public ElectroCoAdapter(ElectroCoV2RequestFactory requests) {
        this.requests = requests;
    }

    @Override
    public BillInquiryResult inquireBill(BillerService service, String accountReference, Map<String, String> fields) {
        String accountId = fields == null ? accountReference : fields.getOrDefault("meterNumber", accountReference);
        requireValidSignature(requests.inquiry(accountId));
        Map<String, String> normalizedFields = new HashMap<>(fields == null ? Map.of() : fields);
        normalizedFields.put("meterNumber", accountId);
        return super.inquireBill(service, accountId, normalizedFields);
    }

    @Override
    public BillerPaymentResult payBill(Payment payment) {
        requireValidSignature(requests.payment(payment));
        return super.payBill(payment);
    }

    @Override
    public com.paylink.backend.features.paymentprocessing.domain.PaymentState queryStatus(String reference) {
        requireValidSignature(requests.statusQuery(reference));
        return super.queryStatus(reference);
    }

    @Override protected String billerReference(Payment payment) { return "ECO-" + payment.getReference(); }

    private void requireValidSignature(ElectroCoV2Request request) {
        if (!requests.hasValidSignature(request)) throw new IllegalStateException("ElectroCo v2 request signature is invalid");
    }
}
