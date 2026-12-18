package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** SOAP/XML mock adapter for AquaCo water bills with bill-amount upper bound validation. */
@Component
public class AquaCoAdapter extends AbstractMockBillerAdapter {
    private static final BigDecimal DEFAULT_WATER_BILL_AMOUNT = new BigDecimal("150.00");
    private final long simulatedDelayMs;

    public AquaCoAdapter(@Value("${paylink.billers.aquaco.simulated-delay-ms:0}") long simulatedDelayMs) {
        this.simulatedDelayMs = Math.max(0L, simulatedDelayMs);
    }

    @Override
    public BillInquiryResult inquireBill(BillerService service, String accountReference, Map<String, String> fields) {
        BillInquiryResult result = super.inquireBill(service, accountReference, fields);
        return new BillInquiryResult(result.billReference(), result.customerName(), result.amount(),
            Map.of("subscriberNo", accountReference, "protocol", "SOAP-XML",
                "soapEnvelope", buildSoapInquiryEnvelope(accountReference)));
    }

    @Override
    public BillerPaymentResult payBill(Payment payment) {
        if (payment == null) throw new IllegalArgumentException("Payment is required");
        if (simulatedDelayMs > 0 && !payment.getAccountFields().containsKey("mockDelayMs")) {
            applySimulatedDelay(Long.toString(simulatedDelayMs));
        }
        String soapRequest = buildSoapPaymentEnvelope(payment);
        if (!soapRequest.contains("<aqu:PaymentRequest>")) {
            throw new IllegalStateException("Invalid AquaCo SOAP payload");
        }
        BigDecimal billedAmount = resolveBilledAmount(payment.getAccountFields());
        if (payment.getAmount().compareTo(billedAmount) > 0) {
            setOutcome(payment.getReference(), PaymentState.Failed);
            String soapFault = buildSoapResponse("FAILED", "AQUA-ERR-OVERPAY",
                "Payment amount exceeds the billed water amount of " + billedAmount + " EGP");
            return parseSoapResponse(billerReference(payment), soapFault);
        }
        BillerPaymentResult mockResult = super.payBill(payment);
        if (mockResult.state() == PaymentState.Failed) {
            String errorCode = payment.getAccountFields().getOrDefault("mockErrorCode", "AQUA-ERR-402");
            String soapFault = buildSoapResponse("FAILED", errorCode, mockResult.message());
            return parseSoapResponse(mockResult.billerReference(), soapFault);
        }
        if (mockResult.state() == PaymentState.Completed) {
            String soapOk = buildSoapResponse("PAID", "000", mockResult.message());
            return parseSoapResponse(mockResult.billerReference(), soapOk);
        }
        return mockResult;
    }

    public String buildSoapInquiryEnvelope(String accountReference) {
        return "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" "
            + "xmlns:aqu=\"http://aquaco.eg/ws\"><soapenv:Body><aqu:BillQueryRequest><aqu:subscriberNo>"
            + escapeXml(accountReference) + "</aqu:subscriberNo></aqu:BillQueryRequest></soapenv:Body></soapenv:Envelope>";
    }

    public String buildSoapPaymentEnvelope(Payment payment) {
        String subscriberNo = payment.getAccountReference() == null ? "" : payment.getAccountReference();
        return "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" "
            + "xmlns:aqu=\"http://aquaco.eg/ws\"><soapenv:Body><aqu:PaymentRequest><aqu:txRef>"
            + escapeXml(payment.getReference()) + "</aqu:txRef><aqu:subscriberNo>"
            + escapeXml(subscriberNo) + "</aqu:subscriberNo><aqu:paidEgp>"
            + payment.getAmount().toPlainString() + "</aqu:paidEgp></aqu:PaymentRequest></soapenv:Body></soapenv:Envelope>";
    }

    BillerPaymentResult parseSoapResponse(String billerReference, String xml) {
        String status = extractTag(xml, "aqu:status");
        String code = extractTag(xml, "aqu:code");
        String detail = extractTag(xml, "aqu:detail");
        if ("PAID".equalsIgnoreCase(status)) {
            return new BillerPaymentResult(billerReference, PaymentState.Completed, detail);
        }
        String message = code.isBlank() ? detail : "[" + code + "] " + detail;
        return new BillerPaymentResult(billerReference, PaymentState.Failed, message);
    }

    private String buildSoapResponse(String status, String code, String detail) {
        return "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" "
            + "xmlns:aqu=\"http://aquaco.eg/ws\"><soapenv:Body><aqu:PaymentResponse><aqu:status>"
            + escapeXml(status) + "</aqu:status><aqu:code>" + escapeXml(code) + "</aqu:code><aqu:detail>"
            + escapeXml(detail) + "</aqu:detail></aqu:PaymentResponse></soapenv:Body></soapenv:Envelope>";
    }

    private BigDecimal resolveBilledAmount(Map<String, String> fields) {
        String raw = fields.get("mockBillAmount");
        if (raw == null || raw.isBlank()) return DEFAULT_WATER_BILL_AMOUNT;
        try { return new BigDecimal(raw.trim()); }
        catch (NumberFormatException error) { throw new IllegalArgumentException("mockBillAmount must be a decimal number"); }
    }

    private static String extractTag(String xml, String tag) {
        String open = "<" + tag + ">";
        String close = "</" + tag + ">";
        int start = xml.indexOf(open);
        int end = xml.indexOf(close);
        if (start < 0 || end <= start) return "";
        return xml.substring(start + open.length(), end);
    }

    private static String escapeXml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    @Override protected String billerReference(Payment payment) { return "AQUA-" + payment.getReference(); }
}
