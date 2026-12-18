package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ElectroCoV2RequestFactory {
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private final byte[] secret;

    public ElectroCoV2RequestFactory(
        @Value("${paylink.billers.electroco.api-secret}") String secret
    ) {
        if (secret == null || secret.isBlank()) throw new IllegalArgumentException("ElectroCo API secret is required");
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public ElectroCoV2Request inquiry(String accountId) {
        String normalizedAccountId = requireAccountId(accountId);
        return signed("INQ-" + normalizedAccountId, normalizedAccountId, null);
    }

    public ElectroCoV2Request statusQuery(String paymentReference) {
        if (paymentReference == null || paymentReference.isBlank())
            throw new IllegalArgumentException("ElectroCo payment reference is required");
        return signed(paymentReference.trim(), "", null);
    }

    public ElectroCoV2Request payment(Payment payment) {
        if (payment == null) throw new IllegalArgumentException("Payment is required");
        String accountId = payment.getAccountFields().getOrDefault("meterNumber", payment.getAccountReference());
        long amountPiasters;
        try {
            amountPiasters = payment.getAmount().movePointRight(2).longValueExact();
        } catch (ArithmeticException error) {
            throw new IllegalArgumentException("ElectroCo v2 requires amounts with at most two decimal places", error);
        }
        return signed(payment.getReference(), requireAccountId(accountId), amountPiasters);
    }

    public boolean hasValidSignature(ElectroCoV2Request request) {
        if (request == null || request.requestSignature() == null) return false;
        String expected = signature(canonicalPayload(request.paymentReference(), request.accountId(), request.amountPiasters()));
        return java.security.MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.US_ASCII),
            request.requestSignature().getBytes(StandardCharsets.US_ASCII)
        );
    }

    private ElectroCoV2Request signed(String reference, String accountId, Long amountPiasters) {
        String canonical = canonicalPayload(reference, accountId, amountPiasters);
        return new ElectroCoV2Request(reference, accountId, amountPiasters, signature(canonical));
    }

    private String signature(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("Could not sign ElectroCo v2 request", error);
        }
    }

    private static String canonicalPayload(String reference, String accountId, Long amountPiasters) {
        return reference + "\n" + accountId + "\n" + (amountPiasters == null ? "" : amountPiasters);
    }

    private static String requireAccountId(String accountId) {
        if (accountId == null || accountId.isBlank()) throw new IllegalArgumentException("ElectroCo account id is required");
        return accountId.trim();
    }
}
