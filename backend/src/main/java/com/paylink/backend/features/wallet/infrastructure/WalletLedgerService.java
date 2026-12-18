package com.paylink.backend.features.wallet.infrastructure;

import com.paylink.backend.features.audit.application.AuditRecorder;
import com.paylink.backend.features.audit.domain.AuditLog;
import com.paylink.backend.features.wallet.application.WalletService;
import com.paylink.backend.features.wallet.domain.LedgerEntry;
import com.paylink.backend.features.wallet.domain.LedgerEntryType;
import com.paylink.backend.features.wallet.domain.Wallet;
import com.paylink.backend.features.wallet.infrastructure.persistence.LedgerEntryEntity;
import com.paylink.backend.features.wallet.infrastructure.persistence.LedgerEntryJpaRepository;
import com.paylink.backend.features.wallet.infrastructure.persistence.WalletEntity;
import com.paylink.backend.features.wallet.infrastructure.persistence.WalletJpaRepository;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WalletLedgerService implements WalletService {
    private static final UUID REVENUE_CUSTOMER_ID = UUID.fromString("00000000-0000-0000-0000-000000000099");
    private final WalletJpaRepository wallets;
    private final LedgerEntryJpaRepository ledger;
    private final AuditRecorder audit;

    public WalletLedgerService(WalletJpaRepository wallets, LedgerEntryJpaRepository ledger, AuditRecorder audit) {
        this.wallets = wallets;
        this.ledger = ledger;
        this.audit = audit;
    }

    @Override
    @Transactional
    public void provisionWallet(UUID customerId) {
        if (customerId == null) throw new IllegalArgumentException("Customer ID is required");
        if (wallets.findByCustomerId(customerId).isPresent()) return;
        wallets.save(new WalletEntity(UUID.randomUUID(), customerId, "EGP"));
    }

    @Override
    @Transactional(readOnly = true)
    public Wallet getWallet(UUID customerId) {
        WalletEntity entity = wallets.findByCustomerId(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for customer " + customerId));
        return toDomain(entity);
    }

    @Override
    @Transactional
    public LedgerEntry topUp(UUID customerId, BigDecimal amount, String reference) {
        return topUp(customerId, amount, reference, customerId, "CUSTOMER");
    }

    @Override
    @Transactional
    public LedgerEntry topUp(UUID customerId, BigDecimal amount, String reference, UUID actorId, String actorRole) {
        return topUp(customerId, amount, reference, "CARD", actorId, actorRole);
    }

    @Override
    @Transactional
    public LedgerEntry topUp(UUID customerId, BigDecimal amount, String reference, String method,
                             UUID actorId, String actorRole) {
        if (!"CARD".equals(method) && !"CASH".equals(method))
            throw new IllegalArgumentException("Top-up method must be CARD or CASH");
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Top-up amount must be positive");
        if (reference == null || reference.isBlank()) throw new IllegalArgumentException("Top-up reference is required");
        if (REVENUE_CUSTOMER_ID.equals(customerId))
            throw new IllegalArgumentException("Platform revenue wallet cannot receive customer top-ups");
        WalletEntity walletEntity = wallets.findByCustomerIdForUpdate(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for customer " + customerId));
        String trimmedRef = reference == null ? null : reference.trim();
        if (trimmedRef != null && ledger.existsByWalletIdAndReferenceAndType(walletEntity.getId(), trimmedRef, LedgerEntryType.TOP_UP)) {
            return ledger.findAllByWalletIdOrderByCreatedAtDesc(walletEntity.getId()).stream()
                .filter(entry -> entry.getType() == LedgerEntryType.TOP_UP && entry.getReference().equals(trimmedRef))
                .findFirst()
                .map(entry -> {
                    if (entry.getAmount().compareTo(amount) != 0)
                        throw new IllegalArgumentException("Top-up reference was already used for a different amount");
                    return new LedgerEntry(entry.getId(), entry.getType(), entry.getAmount(), entry.getReference(), entry.getCreatedAt());
                })
                .orElseThrow();
        }
        Wallet wallet = toDomain(walletEntity);
        LedgerEntry entry = wallet.topUp(amount, reference);
        ledger.save(new LedgerEntryEntity(entry.id(), walletEntity.getId(), entry.type(), entry.amount(),
            entry.reference(), entry.createdAt()));
        auditMovement(actorId != null ? actorId : customerId,
            actorRole != null && !actorRole.isBlank() ? actorRole : "CUSTOMER", entry,
            "Wallet top-up recorded with " + method + " method");
        return entry;
    }

    @Override
    @Transactional
    public LedgerEntry hold(UUID customerId, BigDecimal amount, String reference) {
        return append(customerId, LedgerEntryType.HOLD, amount, reference);
    }

    @Override
    @Transactional
    public boolean tryHold(UUID customerId, BigDecimal amount, String reference) {
        WalletEntity walletEntity = wallets.findByCustomerIdForUpdate(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for customer " + customerId));
        Wallet wallet = toDomain(walletEntity);
        if (wallet.getAvailableBalance().compareTo(amount) < 0) return false;
        LedgerEntry entry = wallet.hold(amount, reference);
        ledger.save(new LedgerEntryEntity(entry.id(), walletEntity.getId(), entry.type(), entry.amount(),
            entry.reference(), entry.createdAt()));
        auditMovement(customerId, entry);
        return true;
    }

    @Override
    @Transactional
    public LedgerEntry releaseHold(UUID customerId, BigDecimal amount, String reference) {
        return append(customerId, LedgerEntryType.RELEASE_HOLD, amount, reference);
    }

    @Override
    @Transactional
    public LedgerEntry captureHold(UUID customerId, BigDecimal amount, String reference) {
        return append(customerId, LedgerEntryType.DEBIT, amount, reference);
    }

    @Override
    @Transactional
    public LedgerEntry refund(UUID customerId, BigDecimal amount, String reference) {
        return append(customerId, LedgerEntryType.REFUND, amount, reference);
    }

    @Override
    @Transactional
    public LedgerEntry refundForApprovedRequest(UUID customerId, BigDecimal amount, String reference, UUID supportId) {
        return append(customerId, LedgerEntryType.REFUND, amount, reference, supportId, "SUPPORT");
    }

    @Override
    @Transactional
    public LedgerEntry creditCommission(UUID agentId, BigDecimal amount, String reference) {
        return append(agentId, LedgerEntryType.COMMISSION, amount, reference);
    }

    @Override
    @Transactional
    public LedgerEntry recordFeeIncome(BigDecimal amount, String reference) {
        WalletEntity revenueWallet = wallets.findByCustomerIdForUpdate(REVENUE_CUSTOMER_ID)
            .orElseThrow(() -> new ResourceNotFoundException("Platform revenue wallet is not configured"));
        if (ledger.existsByWalletIdAndReferenceAndType(revenueWallet.getId(), reference, LedgerEntryType.FEE_INCOME))
            return ledger.findAllByWalletIdOrderByCreatedAtDesc(revenueWallet.getId()).stream()
                .filter(entry -> entry.getType() == LedgerEntryType.FEE_INCOME && entry.getReference().equals(reference))
                .findFirst().map(entry -> new LedgerEntry(entry.getId(), entry.getType(), entry.getAmount(), entry.getReference(), entry.getCreatedAt()))
                .orElseThrow();
        Wallet domain = toDomain(revenueWallet);
        LedgerEntry entry = domain.recordFeeIncome(amount, reference);
        ledger.save(new LedgerEntryEntity(entry.id(), revenueWallet.getId(), entry.type(), entry.amount(), entry.reference(), entry.createdAt()));
        auditMovement(REVENUE_CUSTOMER_ID, "SYSTEM", entry);
        return entry;
    }

    @Override
    @Transactional
    public LedgerEntry reverseFeeIncome(BigDecimal amount, String reference, UUID actorId, String actorRole) {
        if (amount == null || amount.signum() <= 0) return null;
        WalletEntity revenueWallet = wallets.findByCustomerIdForUpdate(REVENUE_CUSTOMER_ID)
            .orElseThrow(() -> new ResourceNotFoundException("Platform revenue wallet is not configured"));
        if (ledger.existsByWalletIdAndReferenceAndType(revenueWallet.getId(), reference, LedgerEntryType.FEE_INCOME))
            throw new IllegalStateException("Fee reversal has already been processed");
        Wallet domain = toDomain(revenueWallet);
        LedgerEntry entry = domain.reverseFeeIncome(amount, reference);
        ledger.save(new LedgerEntryEntity(entry.id(), revenueWallet.getId(), entry.type(), entry.amount(), entry.reference(), entry.createdAt()));
        auditMovement(actorId != null ? actorId : REVENUE_CUSTOMER_ID,
            actorRole != null && !actorRole.isBlank() ? actorRole : "SYSTEM", entry);
        return entry;
    }

    @Override
    @Transactional
    public LedgerEntry reverseCommission(UUID agentId, BigDecimal amount, String reference) {
        return reverseCommission(agentId, amount, reference, agentId);
    }

    @Override
    @Transactional
    public LedgerEntry reverseCommission(UUID agentId, BigDecimal amount, String reference, UUID supportId) {
        WalletEntity walletEntity = wallets.findByCustomerIdForUpdate(agentId)
            .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for agent " + agentId));
        if (ledger.existsByWalletIdAndReferenceAndType(walletEntity.getId(), reference, LedgerEntryType.COMMISSION))
            throw new IllegalStateException("Commission reversal has already been processed");
        Wallet wallet = toDomain(walletEntity);
        LedgerEntry entry = wallet.reverseCommission(amount, reference);
        ledger.save(new LedgerEntryEntity(entry.id(), walletEntity.getId(), entry.type(), entry.amount(), entry.reference(), entry.createdAt()));
        auditMovement(supportId, "SUPPORT", entry);
        return entry;
    }

    private LedgerEntry append(UUID customerId, LedgerEntryType type, BigDecimal amount, String reference) {
        String role = switch (type) {
            case TOP_UP -> "CUSTOMER";
            case COMMISSION -> "AGENT";
            default -> "SYSTEM";
        };
        return append(customerId, type, amount, reference, customerId, role);
    }

    private LedgerEntry append(UUID customerId, LedgerEntryType type, BigDecimal amount, String reference,
                               UUID actorId, String actorRole) {
        WalletEntity walletEntity = wallets.findByCustomerIdForUpdate(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for customer " + customerId));
        if ((type == LedgerEntryType.TOP_UP || type == LedgerEntryType.REFUND || type == LedgerEntryType.COMMISSION
            || type == LedgerEntryType.FEE_INCOME)
            && ledger.existsByWalletIdAndReferenceAndType(walletEntity.getId(), reference, type))
            throw new IllegalStateException("Wallet reference has already been processed");

        Wallet wallet = toDomain(walletEntity);
        LedgerEntry entry = switch (type) {
            case TOP_UP -> wallet.topUp(amount, reference);
            case REFUND -> wallet.refund(amount, reference);
            case COMMISSION -> wallet.creditCommission(amount, reference);
            case HOLD -> wallet.hold(amount, reference);
            case RELEASE_HOLD -> wallet.releaseHold(amount, reference);
            case DEBIT -> wallet.captureHold(amount, reference);
            default -> throw new IllegalArgumentException("Unsupported wallet movement: " + type);
        };

        ledger.save(new LedgerEntryEntity(entry.id(), walletEntity.getId(), entry.type(), entry.amount(), entry.reference(), entry.createdAt()));
        auditMovement(actorId, actorRole, entry);
        return entry;
    }

    private void auditMovement(UUID actorId, LedgerEntry entry) {
        String role = switch (entry.type()) {
            case TOP_UP -> "CUSTOMER";
            case COMMISSION -> "AGENT";
            default -> "SYSTEM";
        };
        auditMovement(actorId, role, entry);
    }

    private void auditMovement(UUID actorId, String role, LedgerEntry entry) {
        auditMovement(actorId, role, entry, "Wallet movement " + entry.type() + " for " + entry.reference());
    }

    private void auditMovement(UUID actorId, String role, LedgerEntry entry, String reason) {
        audit.record(new AuditLog(UUID.randomUUID(), actorId, role, entry.type().name(), "LedgerEntry",
            entry.id(), reason, Instant.now()));
    }

    private Wallet toDomain(WalletEntity entity) {
        List<LedgerEntry> entries = ledger.findAllByWalletIdOrderByCreatedAtDesc(entity.getId()).stream()
            .map(row -> new LedgerEntry(row.getId(), row.getType(), row.getAmount(), row.getReference(), row.getCreatedAt()))
            .toList();
        return new Wallet(entity.getId(), entries);
    }
}
