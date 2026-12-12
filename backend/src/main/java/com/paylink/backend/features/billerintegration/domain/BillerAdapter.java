package com.paylink.backend.features.billerintegration.domain;

import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.util.Map;

public interface BillerAdapter {
    /** TODO: Translate account fields to the biller's protocol and normalize its quote response. */
    BillInquiryResult inquireBill(BillerService service, String accountReference,
                                  Map<String, String> fields);
    /** TODO: Submit the payment using the biller's idempotency/correlation reference. */
    BillerPaymentResult payBill(Payment payment);
    /** TODO: Query biller status for Unknown payment resolution; never infer failure from timeout. */
    PaymentState queryStatus(String reference);
}
