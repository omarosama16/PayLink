package com.paylink.backend.features.wallet.application;

import com.paylink.backend.features.wallet.domain.LedgerEntry;
import com.paylink.backend.features.wallet.domain.Wallet;
import java.math.BigDecimal;
import java.util.UUID;

public interface WalletService {
    /** Provision one empty EGP wallet for a newly registered customer or agent. */
    void provisionWallet(UUID customerId);
    /** Load the customer's wallet with a ledger-derived balance and history. */
    Wallet getWallet(UUID customerId);
    /** Append a successful simulated top-up. */
    LedgerEntry topUp(UUID customerId, BigDecimal amount, String reference);
    /** Append a top-up recording the initiating actor (customer, agent, or staff). */
    default LedgerEntry topUp(UUID customerId, BigDecimal amount, String reference, UUID actorId, String actorRole) {
        return topUp(customerId, amount, reference);
    }
    default LedgerEntry topUp(UUID customerId, BigDecimal amount, String reference, String method,
                              UUID actorId, String actorRole) {
        return topUp(customerId, amount, reference, actorId, actorRole);
    }
    /** Place a concurrency-safe hold. */
    LedgerEntry hold(UUID customerId, BigDecimal amount, String reference);
    /** Place a hold under the wallet lock, returning false if another payment used the remaining balance. */
    boolean tryHold(UUID customerId, BigDecimal amount, String reference);
    /** Release a payment hold after confirmed biller failure. */
    LedgerEntry releaseHold(UUID customerId, BigDecimal amount, String reference);
    /** Capture a payment hold after confirmed biller success. */
    LedgerEntry captureHold(UUID customerId, BigDecimal amount, String reference);
    LedgerEntry refund(UUID customerId, BigDecimal amount, String reference);
    LedgerEntry refundForApprovedRequest(UUID customerId, BigDecimal amount, String reference, UUID supportId);
    LedgerEntry creditCommission(UUID agentId, BigDecimal amount, String reference);
    LedgerEntry recordFeeIncome(BigDecimal amount, String reference);
    default LedgerEntry reverseFeeIncome(BigDecimal amount, String reference, UUID actorId, String actorRole) {
        return null;
    }
    LedgerEntry reverseCommission(UUID agentId, BigDecimal amount, String reference);
    LedgerEntry reverseCommission(UUID agentId, BigDecimal amount, String reference, UUID supportId);
}
