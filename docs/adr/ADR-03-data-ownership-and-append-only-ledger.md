# ADR-03: Data Ownership Across Modules & Append-Only Ledger Storage

* **Status:** Accepted (Phase 1 baseline, enforced in Phase 2)
* **Date:** 2026-11-24 (reviewed 2026-12-17)
* **Deciders:** PayLink Architecture & Data Team

## Context

PayLink holds customer and agent funds in digital wallets, tracks payment lifecycles, and generates daily reconciliation and audit reports. Two critical data architecture decisions are required:
1. Who owns which database tables across the modular monolith?
2. How are wallet balances stored and updated under concurrent load?

## Decision

1. **Strict Module Data Ownership:** Every feature package owns its persistence entities and tables (`customers`/`agents`, `wallets`/`ledger_entries`, `billers`/`services`, `payments`/`payment_transitions`, `fee_and_limit_config`/`fee_rules`, `notifications`, `audit_logs`, `refunds`, `settlement_files`/`settlement_records`/`reconciliation_*`). Cross-module reads/writes go strictly through public application/port contracts (`WalletService`, `CustomerService`, `BillerCatalogService`, `ReconciliationPaymentRepository`).
2. **Append-Only Ledger (`ledger_entries`) with Computed Balances:** `wallets` stores only `(id, customer_id, currency)` — **never** a mutable `available_balance` or `held_balance` column. Every monetary event appends an immutable `LedgerEntry` (`TOP_UP`, `HOLD`, `RELEASE_HOLD`, `DEBIT`, `FEE_INCOME`, `COMMISSION`, `REFUND`), and balances are computed dynamically in `Wallet.getAvailableBalance()` and `Wallet.getHeldBalance()` under `PESSIMISTIC_WRITE` row locks on the `wallets` row.

## Options Considered

| Option | Pros | Cons |
|---|---|---|
| **1. Module-Owned Tables + Append-Only Ledger (Chosen)** | Eliminates balance drift and lost-update anomalies; 100% auditability of every EGP held, released, debited, or refunded; matches `er.puml` and Brief Section 2.3/FR-5. | Computing balances requires scanning the wallet's ledger rows (mitigated by `idx_ledger_entries_wallet_id` index). |
| **2. Mutable Balance Columns (`wallets.available_balance`, `held_balance`)** | O(1) balance reads. | Risk of drift between `wallets` and `ledger_entries`; violates Brief Section 2.3 ("you never overwrite a balance directly"). |
| **3. Shared Database Tables Accessed Directly by Any Service** | Fewer mapper/port classes initially. | Couples modules to internal schemas, breaking modular boundaries and making Phase 2 service extraction impossible. |

## Consequences

* **Positive:** Concurrent payment attempts on the same wallet lock the `wallets` row via `findByCustomerIdForUpdate`, preventing negative balances (Hard Case #4).
* **Positive:** Platform revenue (`FEE_INCOME` and reversals) and agent commissions (`COMMISSION` and reversals) reuse the exact same ledger invariants.
* **Trade-off:** Very long-lived wallets with tens of thousands of entries would eventually benefit from periodic balance snapshots/archiving.
