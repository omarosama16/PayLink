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

@Entity
@Table(name = "payments")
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
        this.amount = amount;
        this.fee = fee;
        this.totalAmount = totalAmount;
        this.currentState = currentState;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.retryCount = retryCount;
    }

    public UUID getId() { return id; }
    public String getReference() { return reference; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getFee() { return fee; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public PaymentState getCurrentState() { return currentState; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getCustomerId() { return customerId; }
    public UUID getWalletId() { return walletId; }
    public UUID getServiceId() { return serviceId; }
    public UUID getAgentId() { return agentId; }
    public Instant getUpdatedAt() { return updatedAt; }
    public int getRetryCount() { return retryCount; }
    public String getOutcomeReason() { return outcomeReason; }

    public void update(Payment payment) {
        currentState = payment.getCurrentState();
        outcomeReason = payment.getOutcomeReason();
        updatedAt = Instant.now();
    }
}
