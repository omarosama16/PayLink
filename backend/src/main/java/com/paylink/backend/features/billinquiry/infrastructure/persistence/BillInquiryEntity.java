package com.paylink.backend.features.billinquiry.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "bill_inquiries")
@Getter
public class BillInquiryEntity {
    @Id private UUID id;
    @Column(name = "service_id", nullable = false) private UUID serviceId;
    @Column(name = "bill_reference", nullable = false, length = 150) private String billReference;
    @Column(name = "account_reference", nullable = false, length = 150) private String accountReference;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "account_fields", nullable = false, columnDefinition = "jsonb") private Map<String, String> accountFields;
    @Column(name = "customer_name", length = 150) private String customerName;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal fee;
    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2) private BigDecimal totalAmount;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb") private Map<String, String> details;
    @Column(name = "requested_by", nullable = false, length = 150) private String requestedBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "payment_id", unique = true) private UUID paymentId;
    @Column(name = "payment_attempt_key", unique = true, length = 150) private String paymentAttemptKey;

    protected BillInquiryEntity() {}

    public BillInquiryEntity(UUID id, UUID serviceId, String billReference, String accountReference,
                             Map<String, String> accountFields,
                             String customerName, BigDecimal amount, BigDecimal fee, BigDecimal totalAmount,
                             Map<String, String> details, String requestedBy, Instant createdAt) {
        this.id = id;
        this.serviceId = serviceId;
        this.billReference = billReference;
        this.accountReference = accountReference;
        this.accountFields = accountFields == null ? Map.of() : Map.copyOf(accountFields);
        this.customerName = customerName;
        this.amount = amount;
        this.fee = fee;
        this.totalAmount = totalAmount;
        this.details = details == null ? Map.of() : Map.copyOf(details);
        this.requestedBy = requestedBy;
        this.createdAt = createdAt;
    }

    public void linkPayment(UUID paymentId) {
        if (paymentId == null) throw new IllegalArgumentException("Payment ID is required");
        if (this.paymentId != null && !this.paymentId.equals(paymentId))
            throw new IllegalStateException("This bill inquiry is already linked to another payment");
        this.paymentId = paymentId;
    }

    public void reservePaymentAttempt(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank())
            throw new IllegalArgumentException("Payment idempotency key is required");
        if (paymentAttemptKey != null && !paymentAttemptKey.equals(idempotencyKey))
            throw new IllegalStateException("This bill inquiry already has a payment attempt");
        paymentAttemptKey = idempotencyKey;
    }
}
