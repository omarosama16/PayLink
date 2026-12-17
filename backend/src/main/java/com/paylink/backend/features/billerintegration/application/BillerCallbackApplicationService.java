package com.paylink.backend.features.billerintegration.application;

import com.paylink.backend.features.agentcommission.application.CommissionAccountingService;
import com.paylink.backend.features.paymentprocessing.application.PaymentOrchestrator;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class BillerCallbackApplicationService {
    private final PaymentOrchestrator payments;
    private final CommissionAccountingService commissions;
    private final CallbackReceiptStore receipts;
    private final String secret;

    public BillerCallbackApplicationService(PaymentOrchestrator payments, CommissionAccountingService commissions,
            CallbackReceiptStore receipts, @Value("${paylink.billers.topupnet.callback-secret:}") String secret) {
        this.payments=payments; this.commissions=commissions; this.receipts=receipts; this.secret=secret;
    }

    @Transactional
    public CallbackResult handle(String billerCode, String signature, String paymentReference, PaymentState state) {
        if (!"TOPUPNET".equalsIgnoreCase(billerCode)) throw new IllegalArgumentException("Callbacks are not enabled for this biller");
        verifySignature(paymentReference, state, signature);
        String normalizedState = state.name();
        if (receipts.exists("TOPUPNET", paymentReference, normalizedState)) return new CallbackResult(normalizedState, true);
        var payment = payments.handlePaymentCallback(paymentReference, state);
        receipts.record("TOPUPNET", paymentReference, normalizedState);
        if (payment.getCurrentState() == PaymentState.Completed) commissions.creditIfEligible(paymentReference);
        return new CallbackResult(payment.getCurrentState().name(), false);
    }

    private void verifySignature(String reference, PaymentState state, String supplied) {
        if (secret == null || secret.isBlank()) throw new IllegalStateException("TopUpNet callback secret is not configured");
        if (supplied == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing callback signature");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String canonical = reference + ":" + state.name();
            String expected = java.util.HexFormat.of().formatHex(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
            if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8)))
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid callback signature");
        } catch (ResponseStatusException e) { throw e; }
        catch (Exception e) { throw new IllegalStateException("Unable to verify callback signature", e); }
    }

    public record CallbackResult(String state, boolean duplicate) {}
}
