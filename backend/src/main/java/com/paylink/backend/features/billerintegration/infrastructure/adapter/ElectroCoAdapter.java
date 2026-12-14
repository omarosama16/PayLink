package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.billerintegration.domain.BillerAdapter;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.util.Map;

public class ElectroCoAdapter implements BillerAdapter {
    /** TODO: Map PayLink inquiry fields to ElectroCo and normalize success/error responses. */
    @Override
    public BillInquiryResult inquireBill(BillerService service, String accountReference,
                                         Map<String, String> fields) {
        throw new UnsupportedOperationException("ElectroCo adapter skeleton");
    }

    /** TODO: Submit the bill payment through ElectroCo and return a normalized result. */
    @Override
    public BillerPaymentResult payBill(Payment payment) {
        throw new UnsupportedOperationException("ElectroCo adapter skeleton");
    }

    /** TODO: Query ElectroCo status and preserve Unknown when the provider cannot confirm an outcome. */
    @Override
    public PaymentState queryStatus(String reference) {
        throw new UnsupportedOperationException("ElectroCo adapter skeleton");
    }
}
