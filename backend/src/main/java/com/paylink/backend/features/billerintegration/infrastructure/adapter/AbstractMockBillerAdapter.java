package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.billinquiry.domain.BillInquiryResult;
import com.paylink.backend.features.billerintegration.domain.BillerAdapter;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

abstract class AbstractMockBillerAdapter implements BillerAdapter {
    private final Map<String, PaymentState> outcomes = new ConcurrentHashMap<>();

    protected abstract String billerReference(Payment payment);

    @Override
    public BillInquiryResult inquireBill(BillerService service, String accountReference, Map<String, String> fields) {
        if (service == null || accountReference == null || accountReference.isBlank())
            throw new IllegalArgumentException("Service and account reference are required");
        Map<String, String> inputs = fields == null ? Map.of() : fields;
        for (String field : service.requiredFields()) {
            if (inputs.get(field) == null || inputs.get(field).isBlank())
                throw new IllegalArgumentException("Required biller field is missing: " + field);
        }
        BigDecimal amount = parseAmount(inputs.get("mockBillAmount"), defaultAmount(service));
        if (amount.signum() <= 0) throw new IllegalArgumentException("Biller returned an invalid bill amount");
        return new BillInquiryResult("MOCK-" + service.id() + "-" + accountReference,
            inputs.getOrDefault("customerName", "PayLink Test Customer"), amount,
            Map.of("accountReference", accountReference, "provider", "mock"));
    }

    @Override
    public BillerPaymentResult payBill(Payment payment) {
        if (payment == null) throw new IllegalArgumentException("Payment is required");
        applySimulatedDelay(payment.getAccountFields().get("mockDelayMs"));
        String outcome = payment.getAccountFields().getOrDefault("mockOutcome", "SUCCESS");
        boolean failed = "FAIL".equalsIgnoreCase(outcome)
            || (payment.getAccountReference() != null && payment.getAccountReference().startsWith("FAIL"));
        if ("UNKNOWN".equalsIgnoreCase(outcome)) return new BillerPaymentResult(billerReference(payment), PaymentState.Unknown, "Provider outcome is pending");
        PaymentState state = failed ? PaymentState.Failed : PaymentState.Completed;
        outcomes.put(payment.getReference(), state);
        String reason = failed ? payment.getAccountFields().getOrDefault("mockFailureReason", "Mock biller refused the payment") : "Mock payment accepted";
        return new BillerPaymentResult(billerReference(payment), state, reason);
    }

    protected void applySimulatedDelay(String delayMsValue) {
        if (delayMsValue == null || delayMsValue.isBlank()) return;
        long delayMs;
        try { delayMs = Long.parseLong(delayMsValue.trim()); }
        catch (NumberFormatException error) { throw new IllegalArgumentException("mockDelayMs must be an integer"); }
        if (delayMs <= 0) return;
        try { Thread.sleep(delayMs); }
        catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Biller call interrupted", interrupted);
        }
    }

    @Override
    public PaymentState queryStatus(String reference) { return outcomes.getOrDefault(reference, PaymentState.Unknown); }

    protected void setOutcome(String reference, PaymentState state) { outcomes.put(reference, state); }
    protected BigDecimal defaultAmount(BillerService service) {
        return switch (service.category()) {
            case ELECTRICITY -> new BigDecimal("350.00");
            case WATER -> new BigDecimal("150.00");
            case MOBILE -> new BigDecimal("50.00");
            case INTERNET -> new BigDecimal("200.00");
        };
    }
    private BigDecimal parseAmount(String value, BigDecimal fallback) {
        if (value == null || value.isBlank()) return fallback;
        try { return new BigDecimal(value); }
        catch (NumberFormatException error) { throw new IllegalArgumentException("mockBillAmount must be a decimal number"); }
    }
}
