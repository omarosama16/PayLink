package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.billerintegration.domain.BillerCallback;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.paymentprocessing.application.PaymentOrchestrator;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class TopUpNetAdapter extends AbstractMockBillerAdapter {
    private final PaymentOrchestrator payments;

    public TopUpNetAdapter(PaymentOrchestrator payments) { this.payments = payments; }

    @Override
    public BillerPaymentResult payBill(Payment payment) {
        BillerPaymentResult result = super.payBill(payment);
        setOutcome(payment.getReference(), PaymentState.Unknown);
        CompletableFuture.delayedExecutor(2, TimeUnit.SECONDS).execute(() -> {
            setOutcome(payment.getReference(), result.state());
            handleCallback(new BillerCallback(payment.getReference(), result.state(), Instant.now(), result.message()));
        });
        return new BillerPaymentResult(result.billerReference(), PaymentState.Unknown, "Accepted for asynchronous processing");
    }

    public void handleCallback(BillerCallback callback) {
        if (callback == null || callback.paymentReference() == null || callback.paymentReference().isBlank()
            || (callback.state() != PaymentState.Completed && callback.state() != PaymentState.Failed))
            throw new IllegalArgumentException("A valid final TopUpNet callback is required");
        payments.handlePaymentCallback(callback.paymentReference(), callback.state(), callback.message());
    }

    @Override protected String billerReference(Payment payment) { return "TOPUP-" + payment.getReference(); }
}
