package com.paylink.backend.features.wallet.application;

import java.math.BigDecimal;
import java.util.UUID;

/** Wallet-owned command contract; callers never write ledger tables directly. */
public interface WalletCommissionCreditPort {
    /** @return true when a new immutable commission movement was appended; false for a duplicate reference. */
    boolean creditCommission(UUID agentCustomerId, UUID paymentId, BigDecimal amount, String reference);
}
