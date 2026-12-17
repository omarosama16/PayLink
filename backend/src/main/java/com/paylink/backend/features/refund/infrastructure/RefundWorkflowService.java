package com.paylink.backend.features.refund.infrastructure;

import com.paylink.backend.features.audit.application.AuditRecorder;
import com.paylink.backend.features.audit.domain.AuditLog;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentEntity;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentJpaRepository;
import com.paylink.backend.features.refund.application.RefundService;
import com.paylink.backend.features.refund.domain.Refund;
import com.paylink.backend.features.refund.infrastructure.persistence.RefundEntity;
import com.paylink.backend.features.refund.infrastructure.persistence.RefundJpaRepository;
import com.paylink.backend.features.wallet.application.WalletService;
import com.paylink.backend.features.wallet.domain.LedgerEntryType;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefundWorkflowService implements RefundService {
    private final RefundJpaRepository refunds;
    private final PaymentJpaRepository payments;
    private final WalletService wallets;
    private final AuditRecorder audit;

    public RefundWorkflowService(RefundJpaRepository refunds, PaymentJpaRepository payments,
                                WalletService wallets, AuditRecorder audit) {
        this.refunds = refunds;
        this.payments = payments;
        this.wallets = wallets;
        this.audit = audit;
    }

    @Override
    @Transactional
    public Refund request(UUID paymentId, UUID customerId, String reason) {
        PaymentEntity payment = payments.findById(paymentId)
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));
        if (!payment.getCustomerId().equals(customerId)) throw new IllegalArgumentException("Payment does not belong to customer");
        if (payment.getCurrentState() != PaymentState.Completed) throw new IllegalStateException("Only completed payments can be refunded");
        if (refunds.existsByPaymentId(paymentId))
            throw new IllegalStateException("A refund request already exists for this payment");
        Refund refund = Refund.requested(UUID.randomUUID(), paymentId, customerId, reason, Instant.now());
        refunds.save(toEntity(refund));
        return refund;
    }

    @Override
    @Transactional
    public Refund approve(UUID refundId, UUID supportId, String actorRole) {
        RefundEntity entity = getForUpdate(refundId);
        Refund approved = toDomain(entity).approve(supportId, Instant.now());
        PaymentEntity payment = payments.findById(entity.getPaymentId())
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + entity.getPaymentId()));
        if (payment.getCurrentState() != PaymentState.Completed) throw new IllegalStateException("Only completed payments can be refunded");

        wallets.refundForApprovedRequest(entity.getCustomerId(), payment.getTotalAmount(), "refund:" + refundId, supportId);
        if (payment.getAgentId() != null) {
            Wallet agentWallet = wallets.getWallet(payment.getAgentId());
            var commission = agentWallet.getEntries().stream()
                .filter(entry -> entry.type() == LedgerEntryType.COMMISSION && entry.reference().equals(payment.getReference()))
                .map(entry -> entry.amount()).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            if (commission.signum() > 0)
                wallets.reverseCommission(payment.getAgentId(), commission, "commission-reversal:" + refundId, supportId);
        }
        Refund completed = approved.markCompleted();
        entity.update(completed);
        audit.record(new AuditLog(UUID.randomUUID(), supportId, actorRole, "REFUND_APPROVED", "Refund",
            refundId, "Approved full refund for payment " + payment.getReference(), Instant.now()));
        return completed;
    }

    @Override
    @Transactional
    public Refund reject(UUID refundId, UUID supportId, String actorRole) {
        RefundEntity entity = getForUpdate(refundId);
        Refund rejected = toDomain(entity).reject(supportId, Instant.now());
        entity.update(rejected);
        audit.record(new AuditLog(UUID.randomUUID(), supportId, actorRole, "REFUND_REJECTED", "Refund",
            refundId, "Rejected refund request: " + rejected.reason(), Instant.now()));
        return rejected;
    }

    @Override
    @Transactional(readOnly = true)
    public Refund getRefund(UUID refundId) {
        return refunds.findById(refundId).map(this::toDomain)
            .orElseThrow(() -> new ResourceNotFoundException("Refund not found: " + refundId));
    }

    private RefundEntity getForUpdate(UUID id) {
        return refunds.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Refund not found: " + id));
    }
    private Refund toDomain(RefundEntity row) {
        return new Refund(row.getId(), row.getPaymentId(), row.getCustomerId(), row.getStatus(), row.getReason(),
            row.getReviewedBy(), row.getRequestedAt(), row.getReviewedAt());
    }
    private RefundEntity toEntity(Refund row) {
        return new RefundEntity(row.id(), row.paymentId(), row.customerId(), row.status(), row.reason(),
            row.reviewedBy(), row.requestedAt(), row.reviewedAt());
    }
}
