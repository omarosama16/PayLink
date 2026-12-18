package com.paylink.backend.features.reconciliation.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.backend.features.audit.domain.AuditLog;
import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import com.paylink.backend.features.billerintegration.domain.BillerCallback;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.billinquiry.domain.BillInquiryQuote;
import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReconciliationAndCatalogDomainTests {
    @Test
    void constructsReconciliationCatalogInquiryAuditAndBillerDomainObjects() {
        SettlementRecord record = new SettlementRecord("BILLER-1", "PL-1", new BigDecimal("100.00"), SettlementStatus.PAID);
        SettlementFile file = new SettlementFile(UUID.randomUUID(), "ELECTROCO", LocalDate.now(), List.of(record));
        assertEquals(1, file.records().size());
        assertThrows(IllegalArgumentException.class,
            () -> new SettlementRecord("", "PL-1", BigDecimal.TEN, SettlementStatus.PAID));
        assertThrows(IllegalArgumentException.class,
            () -> new SettlementRecord("B1", "PL-1", new BigDecimal("-1.00"), SettlementStatus.PAID));
        assertThrows(IllegalArgumentException.class,
            () -> new SettlementFile(UUID.randomUUID(), " ", LocalDate.now(), List.of()));

        ReconciliationDiscrepancy discrepancy = new ReconciliationDiscrepancy(UUID.randomUUID(), "PL-1",
            "BILLER-1", PaymentState.Refunded, SettlementStatus.PAID, "Conflict");
        ReconciliationReport report = new ReconciliationReport(UUID.randomUUID(), Instant.now(), 0, 0, 1, List.of(discrepancy));
        assertEquals(1, report.discrepancyCount());

        Biller biller = new Biller(UUID.randomUUID(), "ELECTROCO", "ElectroCo", "REST_JSON", true);
        BillerService service = new BillerService(UUID.randomUUID(), "Electricity", ServiceCategory.ELECTRICITY,
            List.of("meterNumber"), new BigDecimal("5.00"), new BigDecimal("10000.00"), true);
        assertEquals("ELECTROCO", biller.code());
        assertEquals(ServiceCategory.ELECTRICITY, service.category());

        BillInquiryResult inquiry = new BillInquiryResult("INQ-1", "Sara", new BigDecimal("350.00"), Map.of());
        BillInquiryQuote quote = new BillInquiryQuote(inquiry.billReference(), inquiry.customerName(),
            inquiry.amount(), new BigDecimal("2.50"), new BigDecimal("352.50"), Map.of());
        assertEquals(new BigDecimal("352.50"), quote.totalAmount());

        AuditLog log = new AuditLog(UUID.randomUUID(), UUID.randomUUID(), "ADMIN", "TEST", "Payment",
            UUID.randomUUID(), "Audit test", Instant.now());
        assertEquals("ADMIN", log.actorRole());

        BillerPaymentResult paymentResult = new BillerPaymentResult("ECO-1", PaymentState.Completed, "Paid");
        BillerCallback callback = new BillerCallback("PL-1", PaymentState.Completed, Instant.now(), "OK");
        assertEquals(PaymentState.Completed, paymentResult.state());
        assertEquals(PaymentState.Completed, callback.state());
    }
}
