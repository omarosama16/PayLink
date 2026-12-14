package com.paylink.backend.features.wallet.application;

import com.paylink.backend.features.wallet.domain.LedgerEntry;
import com.paylink.backend.features.wallet.domain.Wallet;
import java.math.BigDecimal;
import java.util.UUID;

public interface WalletService {
    /** TODO: Load the customer's wallet and expose its derived balance and ledger history. */
    Wallet getWallet(UUID customerId);
    /** TODO: Simulate the selected top-up source and append a credit only on success. */
    LedgerEntry topUp(UUID customerId, BigDecimal amount, String reference);
    /** TODO: Place a concurrency-safe hold in the same transaction as payment initiation. */
    LedgerEntry hold(UUID customerId, BigDecimal amount, String reference);
    /** TODO: Release a payment hold once after a confirmed biller failure. */
    LedgerEntry releaseHold(UUID customerId, BigDecimal amount, String reference);
    /** TODO: Capture a payment hold once after a confirmed biller success. */
    LedgerEntry captureHold(UUID customerId, BigDecimal amount, String reference);
}
