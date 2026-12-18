package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;

@Entity
@Table(name = "payments")
@Getter
public class PaymentEntity {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 150)
    private String reference;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 150)
    private String idempotencyKey;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;

    @Column(name = "service_id", nullable = false)
    private UUID serviceId;

    @Column(name = "agent_id")
    private UUID agentId;

    @Column(name = "account_reference", nullable = false, length = 150)
    private String accountReference;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "account_fields", nullable = false, columnDefinition = "jsonb")
    private Map<String, String> accountFields;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal fee;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_state", nullable = false, length = 30)
    private PaymentState currentState;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "next_retry_at")
    private Instant nextRetryAt;

    @Column(name = "outcome_reason", length = 500)
    private String outcomeReason;

    protected PaymentEntity() {}

    PaymentEntity(
        UUID id,
        String reference,
        String idempotencyKey,
        UUID customerId,
        UUID walletId,
        UUID serviceId,
        UUID agentId,
        String accountReference,
        Map<String, String> accountFields,
        BigDecimal amount,
        BigDecimal fee,
        BigDecimal totalAmount,
        PaymentState currentState,
        Instant createdAt,
        Instant updatedAt,
        int retryCount
    ) {
        this.id = id;
        this.reference = reference;
        this.idempotencyKey = idempotencyKey;
        this.customerId = customerId;
        this.walletId = walletId;
        this.serviceId = serviceId;
        this.agentId = agentId;
        this.accountReference = accountReference;
        this.accountFields = accountFields;
        this.amount = amount;
        this.fee = fee;
        this.totalAmount = totalAmount;
        this.currentState = currentState;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.retryCount = retryCount;
    }

    public void update(Payment payment) {
        currentState = payment.getCurrentState();
        outcomeReason = payment.getOutcomeReason();
        retryCount = payment.getRetryCount();
        nextRetryAt = payment.getNextRetryAt();
        updatedAt = Instant.now();
    }
}
