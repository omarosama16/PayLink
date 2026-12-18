package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.util.Map;
import org.springframework.stereotype.Component;

/** NetCo accepts payments into the daily CSV batch; live bill inquiry is unsupported. */
@Component
public class NetCoAdapter extends AbstractMockBillerAdapter {
    @Override
    public BillInquiryResult inquireBill(BillerService service, String accountReference, Map<String, String> fields) {
        throw new IllegalStateException("NetCo does not support live bill inquiry; payments are queued in the daily batch CSV");
    }

    @Override
    public BillerPaymentResult payBill(Payment payment) {
        return new BillerPaymentResult("NETCO-" + payment.getReference(), PaymentState.Unknown,
            "Queued for NetCo daily settlement batch");
    }

    @Override
    public PaymentState queryStatus(String reference) {
        return PaymentState.Unknown;
    }

    @Override
    protected String billerReference(Payment payment) {
        return "NETCO-" + payment.getReference();
    }
}
