package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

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

    @Test
    void oneUnavailableBillerAdapterDoesNotAffectAnotherBiller() {
        BillerAdapter unavailable = new ElectroCoAdapter();
        BillerAdapter healthy = new AquaCoAdapter(0);
        DefaultBillerAdapterFactory factory = new DefaultBillerAdapterFactory(List.of(unavailable, healthy));

        assertThrows(IllegalStateException.class, () -> factory.getAdapter(
            new Biller(UUID.randomUUID(), "ELECTROCO", "ElectroCo", "REST_JSON", true))
            .inquireBill(null, "meter-1", Map.of()));
        assertDoesNotThrow(() -> factory.getAdapter(
            new Biller(UUID.randomUUID(), "AQUACO", "AquaCo", "SOAP_XML", true))
            .inquireBill(new BillerService(UUID.randomUUID(), "Water",
                com.paylink.backend.features.billercatalog.domain.ServiceCategory.WATER,
                List.of("accountNumber"), java.math.BigDecimal.ONE, java.math.BigDecimal.TEN, true),
                "water-1", Map.of("accountNumber", "water-1")));
    }

    private static final class TestUtilityAdapter implements BillerAdapter {
        @Override public BillInquiryResult inquireBill(BillerService service, String accountReference,
                                                       Map<String, String> fields) {
            throw new UnsupportedOperationException();
        }
        @Override public BillerPaymentResult payBill(Payment payment) { throw new UnsupportedOperationException(); }
        @Override public PaymentState queryStatus(String reference) { return PaymentState.Unknown; }
    }

    private static final class ElectroCoAdapter implements BillerAdapter {
        @Override public BillInquiryResult inquireBill(BillerService service, String accountReference,
                                                       Map<String, String> fields) {
            throw new IllegalStateException("ElectroCo unavailable");
        }
        @Override public BillerPaymentResult payBill(Payment payment) { throw new IllegalStateException("ElectroCo unavailable"); }
        @Override public PaymentState queryStatus(String reference) { return PaymentState.Unknown; }
    }
}
