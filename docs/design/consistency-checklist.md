# Design Consistency Checklist

Review scope: Phase 1 architecture deliverables owned by Mohamed, checked against
the student brief and the shared feature boundaries.

| Check | Result | Evidence |
|---|---|---|
| Payment state names and nine allowed transitions agree | Pass | `state-payment.puml`, `class-domain.puml`, `PaymentState`, and `V1__initial_schema.sql` use the same eight states. The state diagram contains the nine transitions from section 2.5; `[*]` start/final markers are not payment states. |
| Completed, Rejected, and Refunded are final; Unknown is not refundable | Pass | State diagram terminal markers and both sequence diagrams show Unknown resolving only to Completed or Failed. Failed must occur before the failed-payment release reaches Refunded. |
| Wallet balances are derived, not stored | Pass | `Wallet` derives available and held values from ledger entries. `wallets` in `er.puml` and the SQL migration contain no balance columns. |
| Domain and database entities agree | Pass | Customer, Agent, Wallet, LedgerEntry, Biller, BillerService, Payment, PaymentTransition, fee configuration/rules, Notification, AuditLog, and settlement/reconciliation records are represented in both artifacts. SQL adds implementation metadata such as retry counts and timestamps. |
| Payment identifiers and money fields agree | Pass | Payment has reference, idempotency key, amount, fee, total, state, and creation time in the class model and `payments` table. Monetary storage uses `NUMERIC(19,2)`. |
| Actors and payment/refund participants agree | Pass | Customer, Agent, Support, Admin, Biller, and notification provider roles appear in the use case and applicable sequences. System components are modeled as participants, not human actors. |
| Biller protocol changes remain isolated | Pass | Payment processing depends on the `BillerAdapter` contract; provider-specific adapters implement it. ElectroCo version and encoding changes remain in that adapter. |
| Money and admin changes are auditable | Pass | `AuditLog` and `audit_logs` carry actor, action, target, reason, and timestamp; the payment sequences record audit outcomes around money movement. |

## Corrections made during implementation review

1. The Java payment and wallet domain methods were still scaffolds despite the
   diagrams describing their behavior. Implemented legal state transitions,
   transition history, duplicate callback handling with audit records, ledger
   based balance calculations, and checked hold/capture/release operations.
2. Refund lifecycle methods were unimplemented. Implemented pending support review,
   reviewer metadata, and guards against repeated or out-of-order decisions.
3. Refund of a completed payment is a separate Phase 2 support-approved process;
   it does not add a transition out of the final `Completed` state in the required
   payment state machine. The existing failed-payment sequence describes only
   definitive failure and hold release.

This checklist validates design consistency. It does not claim that the full
backend or automated hard-case coverage is complete. The wallet, audit, payment
history, payment outcome, retry-policy, refund, and daily-report implementations
are now present. The HTTP payment-creation route still needs a composition adapter
that resolves customer/catalog data, fee configuration, fraud policy, and a biller
adapter from the other feature modules. The existing APIs for those modules are
still interfaces or skeletons, so the creation route cannot safely invent those
values. Daily totals are available as an application service; authorization and an
admin HTTP endpoint depend on the repository's authentication policy.
