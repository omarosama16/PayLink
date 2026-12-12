package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.billerintegration.domain.BillerAdapter;
import com.paylink.backend.features.billerintegration.domain.BillerCallback;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.util.Map;

public class TopUpNetAdapter implements BillerAdapter {
    /** TODO: Map PayLink inquiry fields to TopUpNet and normalize success/error responses. */
    @Override
    public BillInquiryResult inquireBill(BillerService service, String accountReference,
                                         Map<String, String> fields) {
        throw new UnsupportedOperationException("TopUpNet adapter skeleton");
    }

    /** TODO: Submit the top-up through TopUpNet with a stable idempotency reference. */
    @Override
    public BillerPaymentResult payBill(Payment payment) {
        throw new UnsupportedOperationException("TopUpNet adapter skeleton");
    }

    /** TODO: Query TopUpNet status and preserve Unknown when the provider cannot confirm an outcome. */
    @Override
    public PaymentState queryStatus(String reference) {
        throw new UnsupportedOperationException("TopUpNet adapter skeleton");
    }

    /** TODO: Authenticate, validate and deduplicate callbacks before forwarding the outcome to payment processing. */
    public void handleCallback(BillerCallback callback) {
        throw new UnsupportedOperationException("TopUpNet callback skeleton");
    }
}
