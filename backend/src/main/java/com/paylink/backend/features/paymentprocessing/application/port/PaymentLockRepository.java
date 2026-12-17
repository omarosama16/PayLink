package com.paylink.backend.features.paymentprocessing.application.port;

public interface PaymentLockRepository {
    void acquireIdempotencyLock(String key);
}
