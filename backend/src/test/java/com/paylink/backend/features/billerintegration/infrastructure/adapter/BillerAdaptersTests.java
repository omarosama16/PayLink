package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BillerAdaptersTests {
    @Test
    void aquaCoUsesSoapXmlAndRejectsPaymentsAboveBillAmount() {
        AquaCoAdapter aquaCo = new AquaCoAdapter(0);
        BillerService water = new BillerService(UUID.randomUUID(), "Water", ServiceCategory.WATER,
            List.of("accountNumber"), new BigDecimal("5.00"), new BigDecimal("10000.00"), true);

        var inquiry = aquaCo.inquireBill(water, "W-100", Map.of("accountNumber", "W-100", "mockBillAmount", "150.00"));
        assertEquals("SOAP-XML", inquiry.details().get("protocol"));
        assertTrue(inquiry.details().get("soapEnvelope").contains("<aqu:BillQueryRequest>"));

        Payment overpay = Payment.initiate(UUID.randomUUID(), "PL-aqua-over", "k-aqua-1",
            new BigDecimal("200.00"), new BigDecimal("2.50"), "W-100",
            Map.of("accountNumber", "W-100", "mockBillAmount", "150.00"), Instant.now());
        BillerPaymentResult rejected = aquaCo.payBill(overpay);
        assertEquals(PaymentState.Failed, rejected.state());
        assertTrue(rejected.message().contains("AQUA-ERR-OVERPAY"));

        Payment valid = Payment.initiate(UUID.randomUUID(), "PL-aqua-ok", "k-aqua-2",
            new BigDecimal("150.00"), new BigDecimal("2.50"), "W-100",
            Map.of("accountNumber", "W-100", "mockBillAmount", "150.00"), Instant.now());
        BillerPaymentResult paid = aquaCo.payBill(valid);
        assertEquals(PaymentState.Completed, paid.state());
    }

    @Test
    void netCoRejectsLiveInquiryAndQueuesPaymentsForBatch() {
        NetCoAdapter netCo = new NetCoAdapter();
        BillerService internet = new BillerService(UUID.randomUUID(), "Internet", ServiceCategory.INTERNET,
            List.of("accountNumber"), new BigDecimal("5.00"), new BigDecimal("10000.00"), true);

        assertThrows(IllegalStateException.class,
            () -> netCo.inquireBill(internet, "NET-1", Map.of("accountNumber", "NET-1")));

        Payment payment = Payment.initiate(UUID.randomUUID(), "PL-netco-1", "k-netco-1",
            new BigDecimal("100.00"), new BigDecimal("2.00"), "NET-1",
            Map.of("accountNumber", "NET-1"), Instant.now());
        BillerPaymentResult result = netCo.payBill(payment);
        assertEquals(PaymentState.Unknown, result.state());
        assertEquals(PaymentState.Unknown, netCo.queryStatus(payment.getReference()));
    }
}
