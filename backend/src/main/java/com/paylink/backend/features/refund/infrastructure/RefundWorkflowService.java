package com.paylink.backend.features.refund.infrastructure;

import com.paylink.backend.features.audit.application.AuditRecorder;
import com.paylink.backend.features.audit.domain.AuditLog;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentEntity;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentJpaRepository;
import com.paylink.backend.features.refund.application.RefundService;
import com.paylink.backend.features.refund.domain.Refund;
import com.paylink.backend.features.refund.domain.RefundStatus;
import com.paylink.backend.features.refund.infrastructure.persistence.RefundEntity;
import com.paylink.backend.features.refund.infrastructure.persistence.RefundJpaRepository;
import com.paylink.backend.features.wallet.application.WalletService;
import com.paylink.backend.features.wallet.domain.LedgerEntryType;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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
        audit.record(new AuditLog(UUID.randomUUID(), customerId, "CUSTOMER", "REFUND_REQUESTED", "Refund",
            refund.id(), "Requested refund for payment " + payment.getReference() + ": " + refund.reason(), Instant.now()));
        return refund;
    }

    @Override
    @Transactional
    public Refund approve(UUID refundId, UUID supportId, String actorRole) {
        RefundEntity entity = getForUpdate(refundId);
        Refund approved = toDomain(entity).approve(supportId, Instant.now());
        PaymentEntity paymentSnapshot = payments.findById(entity.getPaymentId())
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + entity.getPaymentId()));
        PaymentEntity payment = payments.findByReferenceForUpdate(paymentSnapshot.getReference())
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + entity.getPaymentId()));
        if (payment.getCurrentState() != PaymentState.Completed) throw new IllegalStateException("Only completed payments can be refunded");

        wallets.refundForApprovedRequest(entity.getCustomerId(), payment.getTotalAmount(), "refund:" + refundId, supportId);
        if (payment.getFee() != null && payment.getFee().signum() > 0) {
            wallets.reverseFeeIncome(payment.getFee(), "fee-reversal:" + refundId, supportId, actorRole);
        }
        if (payment.getAgentId() != null) {
            Wallet agentWallet = wallets.getWallet(payment.getAgentId());
            BigDecimal commission = agentWallet.getEntries().stream()
                .filter(entry -> entry.type() == LedgerEntryType.COMMISSION && entry.reference().equals(payment.getReference()))
                .map(entry -> entry.amount()).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (commission.signum() > 0) {
                if (agentWallet.getAvailableBalance().compareTo(commission) >= 0) {
                    wallets.reverseCommission(payment.getAgentId(), commission, "commission-reversal:" + refundId, supportId);
                } else {
                    audit.record(new AuditLog(UUID.randomUUID(), supportId, actorRole, "AGENT_COMMISSION_REVERSAL_SHORTFALL",
                        "Agent", payment.getAgentId(),
                        "Agent balance could not cover commission reversal of " + commission + " for refund " + refundId,
                        Instant.now()));
                }
            }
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
        return reject(refundId, supportId, actorRole, null);
    }

    @Override
    @Transactional
    public Refund reject(UUID refundId, UUID supportId, String actorRole, String reason) {
        RefundEntity entity = getForUpdate(refundId);
        Refund rejected = toDomain(entity).reject(supportId, Instant.now());
        entity.update(rejected);
        String auditReason = reason != null && !reason.isBlank() ? reason.trim() : rejected.reason();
        audit.record(new AuditLog(UUID.randomUUID(), supportId, actorRole, "REFUND_REJECTED", "Refund",
            refundId, "Rejected refund request: " + auditReason, Instant.now()));
        return rejected;
    }

    @Override
    @Transactional(readOnly = true)
    public Refund getRefund(UUID refundId) {
        return refunds.findById(refundId).map(this::toDomain)
            .orElseThrow(() -> new ResourceNotFoundException("Refund not found: " + refundId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Refund> listRefunds(RefundStatus status) {
        List<RefundEntity> rows = status == null
            ? refunds.findAllByOrderByRequestedAtDesc()
            : refunds.findAllByStatusOrderByRequestedAtDesc(status);
        return rows.stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Refund> listForCustomer(UUID customerId) {
        return refunds.findTop50ByCustomerIdOrderByRequestedAtDesc(customerId).stream().map(this::toDomain).toList();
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
