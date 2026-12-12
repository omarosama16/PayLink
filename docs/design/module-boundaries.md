# PayLink Feature Boundaries and Ownership

This document defines the agreed feature work split and the design-time boundaries
between feature packages. It does not describe completed business behavior. Feature
IDs refer to the traceability matrix in [`../features.md`](../features.md).

## Ownership

| Owner | Features | Primary packages |
|---|---|---|
| Mohamed | F-02, F-05, F-10, F-13 | `wallet`, `paymentprocessing`, `refund`, `audit` |
| Omar | F-03, F-06, F-09, F-12 | `billercatalog`, `agentcommission`, `billerintegration`, `reconciliation` |
| Youssef | F-01, F-04, F-07, F-08, F-11 | `customer`, `billinquiry`, `fraudchecks`, `feeconfig`, `notifications` |

F-13 spans auditing, payment lookup, and optional reporting. `audit` owns the audit
recording contract; payment history queries remain owned by `paymentprocessing`,
while aggregate report queries belong to the feature that owns the underlying data.
This avoids introducing a second owner for payment state or wallet records.

## Package responsibilities and data ownership

| Feature | Owns the policy and records for | Main contracts already represented in code |
|---|---|---|
| F-01 Customer and account control | Customer profile, verification level, block status, agent identity | `CustomerService`, `CustomerRepository` |
| F-02 Wallet and ledger | Wallet identity and append-only ledger movements; balances are derived | `WalletService`, `Wallet`, `LedgerEntry` |
| F-03 Biller catalog | Biller/service metadata, input schema, active status and amount bounds | `BillerCatalogService`, `Biller`, `BillerService` |
| F-04 Inquiry and quote | Inquiry result and quote composition for a selected service | `BillInquiryService`, `BillInquiryQuote` |
| F-05 Payment orchestration | Payment identity, idempotency, lifecycle and transition history | `PaymentOrchestrator`, `Payment`, `PaymentTransition` |
| F-06 Agent commission | Commission calculation and commission decision tied to completion | `CommissionCalculator` |
| F-07 Fraud and limits | Ordered fraud policies and rejection reasons | `FraudCheckHandler`, concrete checks, `FraudCheckResult` |
| F-08 Fees and configuration | Fee rules, runtime limits, promotion window and fee calculation | `FeeCalculator`, `FeeConfigurationService`, `FeeStrategy` |
| F-09 Biller integration | Protocol translation, normalized results, callback contract | `BillerAdapter`, `BillerAdapterFactory`, adapter implementations |
| F-10 Failure release and refund | Release after definitive failure, Unknown guard, support-reviewed completed refund | `RefundService`, payment/wallet contracts |
| F-11 Notifications | Delivery records, channel/provider boundary and retry policy | `PaymentEventListener`, `NotificationService`, `NotificationProvider` |
| F-12 Reconciliation | Imported settlement records, comparison result and discrepancies | `ReconciliationService`, settlement domain types |
| F-13 Audit, lookup and reports | Audit record format and cross-feature reporting requirements | `AuditRecorder`; payment lookup remains a payment query |

The PostgreSQL database is shared by this modular monolith, but each feature owns
the meaning and lifecycle of its records. Other features request changes through its
application/domain contracts; they do not write directly to another feature's tables.
JPA entities and SQL tables remain infrastructure details, not cross-feature APIs.

## Allowed collaboration paths

```mermaid
flowchart LR
  F01[F-01 Customer] --> F02[F-02 Wallet]
  F03[F-03 Catalog] --> F04[F-04 Inquiry]
  F03 --> F05[F-05 Payment]
  F04 --> F05
  F08[F-08 Fees] --> F04
  F08 --> F05
  F07[F-07 Fraud] --> F05
  F09[F-09 Biller adapters] --> F04
  F09 --> F05
  F05 --> F02
  F05 --> F06[F-06 Commission]
  F05 --> F11[F-11 Notifications]
  F05 --> F10[F-10 Failure/refund]
  F12[F-12 Reconciliation] --> F05
  F12 --> F10
  F01 -. account/admin audit .-> F13[F-13 Audit]
  F02 -. money movement audit .-> F13
  F03 -. admin audit .-> F13
  F05 -. payment/admin audit .-> F13
```

Arrows indicate a contract or event relationship, not permission to access another
feature's persistence tables. In Phase 1, notifications may observe in-process
payment events. The planned Phase 2 broker/outbox evolution is documented in
[`architecture.md`](architecture.md); it does not change feature ownership.

## Design constraints for implementation

- Keep payment and wallet writes within an explicit consistency boundary. Idempotency
  identity, hold creation, state transition, and audit outcome need a documented
  transaction and concurrency approach before implementation.
- Only definitive biller failure permits releasing an in-flight hold. `Unknown`
  retains the hold until callback, status query, or reconciliation resolves it.
- A failed payment's released hold is distinct from the optional Phase 2 refund of a
  completed payment. The latter requires support approval and ledger/commission
  reversal; it does not add a transition out of the final `Completed` state in the
  required eight-state machine.
- Biller protocol details stay in F-09 adapters. ElectroCo API v2 field names,
  piaster conversion, and signing must be isolated there so other features retain
  the same normalized contract.
- Fee and limit values are configuration data. Monetary values use exact decimal
  types and the schema's `NUMERIC(19,2)` representation.
- Notifications and reconciliation failures cannot silently change a completed
  payment or erase a reconciliation discrepancy.

## Design artifacts

The required Phase 1 artifacts are the use case, domain class, payment and refund
sequences, payment state, and ER diagrams in this directory. The ER diagram models
the shared relational schema; the ownership table above describes logical ownership.
This boundary document complements those diagrams with the team work split and
cross-feature contracts.
