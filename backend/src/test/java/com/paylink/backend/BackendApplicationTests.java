package com.paylink.backend;

import org.junit.jupiter.api.Test;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.paymentprocessing.domain.RetryPolicy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BackendApplicationTests {
    @Test
    void paymentStateContainsExactlyEightCanonicalStates() {
        assertEquals(8, PaymentState.values().length);
    }

    @Test
    void unknownPaymentRetryPolicyUsesThreeAttempts() {
        assertEquals(3, RetryPolicy.defaultPolicy().maxAttempts());
        assertEquals(3, RetryPolicy.defaultPolicy().retryDelays().size());
    }
}
