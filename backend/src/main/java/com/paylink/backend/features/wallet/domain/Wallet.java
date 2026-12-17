package com.paylink.backend.features.wallet.domain;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

public class Wallet {
    private UUID id;
    private Currency currency = Currency.getInstance("EGP");

    public UUID getId() { return id; }
    public Currency getCurrency() { return currency; }

    /** TODO: Append a credit ledger entry; do not mutate a stored balance. */
    public LedgerEntry topUp(BigDecimal amount, String reference) {
        throw new UnsupportedOperationException("Wallet top-up skeleton");
    }

    /** TODO: Append a hold only when the derived available balance covers the amount. */
    public LedgerEntry hold(BigDecimal amount, String reference) {
        throw new UnsupportedOperationException("Wallet hold skeleton");
    }

    /** TODO: Append a compensating entry that releases an existing payment hold exactly once. */
    public LedgerEntry releaseHold(BigDecimal amount, String reference) {
        throw new UnsupportedOperationException("Wallet hold-release skeleton");
    }

    /** TODO: Consume an existing hold after confirmed payment without allowing overdraw. */
    public LedgerEntry captureHold(BigDecimal amount, String reference) {
        throw new UnsupportedOperationException("Wallet capture skeleton");
    }

    /** TODO: Derive available funds from append-only ledger entries and active holds. */
    public BigDecimal getAvailableBalance() {
        throw new UnsupportedOperationException("Balance aggregation skeleton");
    }

    /** TODO: Derive held funds from ledger entries; never persist a mutable balance. */
    public BigDecimal getHeldBalance() {
        throw new UnsupportedOperationException("Held-balance aggregation skeleton");
    }
}
