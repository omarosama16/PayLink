package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.billerintegration.domain.BillerAdapter;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ElectroCoAdapter extends AbstractMockBillerAdapter {
    @Override protected String billerReference(Payment payment) { return "ECO-" + payment.getReference(); }
}
