package com.paylink.backend.features.billerintegration.domain;

import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.util.Map;

public interface BillerAdapter {
    BillInquiryResult inquireBill(BillerService service, String accountReference,
                                  Map<String, String> fields);
    BillerPaymentResult payBill(Payment payment);
    PaymentState queryStatus(String reference);
}
