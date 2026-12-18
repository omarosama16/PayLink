package com.paylink.backend.features.wallet.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.UUID;

public class Wallet {
    private UUID id;
    private Currency currency = Currency.getInstance("EGP");
    private final List<LedgerEntry> entries = new ArrayList<>();

    public Wallet() { this(UUID.randomUUID(), List.of()); }

    public Wallet(UUID id, List<LedgerEntry> entries) {
        if (id == null || entries == null) throw new IllegalArgumentException("Wallet id and ledger entries are required");
        this.id = id;
        this.entries.addAll(entries);
    }

    public UUID getId() { return id; }
    public Currency getCurrency() { return currency; }
    public List<LedgerEntry> getEntries() { return List.copyOf(entries); }

    /** Append a credit ledger entry; do not mutate a stored balance. */
    public LedgerEntry topUp(BigDecimal amount, String reference) {
        return append(LedgerEntryType.TOP_UP, amount, reference);
    }

    public LedgerEntry refund(BigDecimal amount, String reference) {
        return append(LedgerEntryType.REFUND, amount, reference);
    }

    public LedgerEntry creditCommission(BigDecimal amount, String reference) {
        return append(LedgerEntryType.COMMISSION, amount, reference);
    }

    public LedgerEntry recordFeeIncome(BigDecimal amount, String reference) {
        return append(LedgerEntryType.FEE_INCOME, amount, reference);
    }

    public LedgerEntry reverseFeeIncome(BigDecimal amount, String reference) {
        validateAmount(amount);
        return appendSigned(LedgerEntryType.FEE_INCOME, amount.negate(), reference);
    }

    public LedgerEntry reverseCommission(BigDecimal amount, String reference) {
        validateAmount(amount);
        if (getAvailableBalance().compareTo(amount) < 0)
            throw new IllegalStateException("Agent wallet cannot cover the commission reversal");
        return appendSigned(LedgerEntryType.COMMISSION, amount.negate(), reference);
    }

    /** Append a hold only when the derived available balance covers the amount. */
    public LedgerEntry hold(BigDecimal amount, String reference) {
        validateAmount(amount);
        validateReference(reference);
        if (entries.stream().anyMatch(entry -> entry.type() == LedgerEntryType.HOLD && entry.reference().equals(reference)))
            throw new IllegalStateException("A hold already exists for this reference");
        if (getAvailableBalance().compareTo(amount) < 0) throw new IllegalStateException("Insufficient available balance");
        return append(LedgerEntryType.HOLD, amount, reference);
    }

    /** Append a compensating entry that releases the matching payment hold. */
    public LedgerEntry releaseHold(BigDecimal amount, String reference) {
        validateAmount(amount);
        if (heldFor(reference).compareTo(amount) != 0) throw new IllegalStateException("Release must match the remaining hold");
        return append(LedgerEntryType.RELEASE_HOLD, amount, reference);
    }

    /** Consume an existing hold after confirmed payment without allowing overdraw. */
    public LedgerEntry captureHold(BigDecimal amount, String reference) {
        validateAmount(amount);
        if (heldFor(reference).compareTo(amount) != 0) throw new IllegalStateException("Capture must match the remaining hold");
        return append(LedgerEntryType.DEBIT, amount, reference);
    }

    /** Derive available funds from append-only ledger entries and active holds. */
    public BigDecimal getAvailableBalance() {
        return entries.stream().map(e -> switch (e.type()) {
            case TOP_UP, RELEASE_HOLD, REFUND, COMMISSION, FEE_INCOME -> e.amount();
            case HOLD -> e.amount().negate();
            default -> BigDecimal.ZERO;
        }).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Derive held funds from ledger entries; never persist a mutable balance. */
    public BigDecimal getHeldBalance() {
        return entries.stream().map(e -> switch (e.type()) {
            case HOLD -> e.amount();
            case RELEASE_HOLD, DEBIT -> e.amount().negate();
            default -> BigDecimal.ZERO;
        }).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal heldFor(String reference) {
        return entries.stream().filter(e -> e.reference().equals(reference)).map(e -> switch (e.type()) {
            case HOLD -> e.amount();
            case RELEASE_HOLD, DEBIT -> e.amount().negate();
            default -> BigDecimal.ZERO;
        }).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private LedgerEntry append(LedgerEntryType type, BigDecimal amount, String reference) {
        validateAmount(amount);
        return appendSigned(type, amount, reference);
    }

    private LedgerEntry appendSigned(LedgerEntryType type, BigDecimal amount, String reference) {
        validateReference(reference);
        LedgerEntry entry = new LedgerEntry(UUID.randomUUID(), type, amount, reference.trim(), Instant.now());
        entries.add(entry);
        return entry;
    }

    private static void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Amount must be positive");
    }

    private static void validateReference(String reference) {
        if (reference == null || reference.isBlank()) throw new IllegalArgumentException("Reference is required");
    }
}
