package com.paylink.backend.features.billerintegration.infrastructure.persistence;

import com.paylink.backend.features.billerintegration.application.CallbackReceiptStore;
import org.springframework.stereotype.Component;

@Component
public class CallbackReceiptStoreAdapter implements CallbackReceiptStore {
    private final BillerCallbackReceiptRepository repository;
    public CallbackReceiptStoreAdapter(BillerCallbackReceiptRepository repository) { this.repository=repository; }
    @Override public boolean exists(String billerCode, String paymentReference, String state) {
        return repository.existsByBillerCodeAndPaymentReferenceAndState(billerCode, paymentReference, state);
    }
    @Override public void record(String billerCode, String paymentReference, String state) {
        repository.saveAndFlush(new BillerCallbackReceiptEntity(billerCode, paymentReference, state));
    }
}
