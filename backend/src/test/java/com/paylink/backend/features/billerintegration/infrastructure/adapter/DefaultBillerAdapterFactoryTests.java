package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import static org.junit.jupiter.api.Assertions.assertSame;

import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.billerintegration.domain.BillerAdapter;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DefaultBillerAdapterFactoryTests {
    @Test
    void discoversNewAdapterByClassNameWithoutChangingOtherModules() {
        BillerAdapter adapter = new TestUtilityAdapter();
        DefaultBillerAdapterFactory factory = new DefaultBillerAdapterFactory(List.of(adapter));

        assertSame(adapter, factory.getAdapter(new Biller(UUID.randomUUID(), "TESTUTILITY", "Test Utility", "MOCK", true)));
    }

    private static final class TestUtilityAdapter implements BillerAdapter {
        @Override public BillInquiryResult inquireBill(BillerService service, String accountReference,
                                                       Map<String, String> fields) {
            throw new UnsupportedOperationException();
        }
        @Override public BillerPaymentResult payBill(Payment payment) { throw new UnsupportedOperationException(); }
        @Override public PaymentState queryStatus(String reference) { return PaymentState.Unknown; }
    }
}
