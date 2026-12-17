package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import org.springframework.stereotype.Component;

/** NetCo accepts payments into the daily CSV batch; settlement confirms the final outcome later. */
@Component
public class NetCoAdapter extends AbstractMockBillerAdapter {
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
