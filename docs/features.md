# PayLink — Project Feature Breakdown (Documentation-Driven)

> **Source Basis:** Derived strictly from [`docs/requirements.md`](./requirements.md), [`docs/design/architecture.md`](./design/architecture.md), [`docs/design/class-domain.puml`](./design/class-domain.puml), [`docs/design/er.puml`](./design/er.puml), [`docs/design/state-payment.puml`](./design/state-payment.puml), [`docs/design/usecase.puml`](./design/usecase.puml), [`docs/design/sequence-pay-bill.puml`](./design/sequence-pay-bill.puml), [`docs/design/sequence-refund-failed.puml`](./design/sequence-refund-failed.puml), and [`PayLink Year Work Project - Student Brief.md`](../PayLink%20Year%20Work%20Project%20-%20Student%20Brief.md).
>
> **Architecture:** Layered Modular Monolith (Java 21, Spring Boot, PostgreSQL, Next.js, Docker / Docker Compose, GitHub Actions) following Clean Architecture's Dependency Rule.

---

## Feature Index & Traceability Matrix

| Feature ID | Feature Name | Owner | Primary Module(s) | Functional Requirements & Stories | Hard Cases | Priority / Scope |
|---|---|---|---|---|---|---|
| **F-01** | Customer & Agent Onboarding, Verification & Account Control | Youssef | Customer | FR-1 (US-01), FR-2 (US-02), FR-21 (US-21) | — | Must / Should (Phase 1+2) |
| **F-02** | Digital Wallet & Immutable Append-Only Ledger | Mohamed | Wallet | FR-3 (US-03), FR-4 (US-04), FR-5 (US-05) | HC-4 (US-29) | Must |
| **F-03** | Biller Catalog & Dynamic Service Discovery | Omar | Biller Catalog | FR-6 (US-06), FR-7 (US-07) | — | Must |
| **F-04** | Bill Inquiry & Pre-Payment Quote | Youssef | Bill Inquiry, Biller Integration, Fee Config | FR-8 (US-08) | — | Must |
| **F-05** | Core Bill Payment Orchestration, State Machine & Idempotency | Mohamed | Payment Processing | FR-9 (US-09), FR-10 (US-10), FR-11 (US-11), FR-12 (US-12), FR-13 (US-13), FR-20 (US-20) | HC-1, HC-2, HC-4 | Must |
| **F-06** | Agent-Assisted Payments & Commission Accounting | Omar | Agent Commission, Customer, Wallet | FR-17 (US-17) | — | Should |
| **F-07** | Fraud Checks & Risk Rules Engine | Youssef | Fraud Checks | FR-18 (US-18), FR-19 (US-19), FR-21 (US-21) | — | Must / Should |
| **F-08** | Dynamic Fees, Promotions & Runtime Configuration | Youssef | Fee Config | FR-16 (US-16), FR-24 (US-24) | — | Must / Should |
| **F-09** | Multi-Protocol Biller Integration & Async Callbacks | Omar | Biller Integration | FR-14 (US-14), FR-15 (US-15) | HC-6, HC-8 (US-30) | Must (+ Phase 2 CRs) |
| **F-10** | Failure Refunds, Hold Release & Unknown Payment Guard | Mohamed | Refund, Payment Processing, Wallet | FR-12 (US-12), FR-13 / Sec 2.5 (US-31), FR-27 (US-27) | HC-3 | Must (+ Phase 2 Could) |
| **F-11** | Decoupled Customer Notifications & Retry Queue | Youssef | Notifications | FR-22 (US-22), FR-23 (US-23) | HC-5 | Must / Should (+ Phase 2 Broker) |
| **F-12** | Nightly Settlement & Reconciliation | Omar | Reconciliation | FR-26 (US-26) | HC-7 | Should (+ Phase 2 Broker) |
| **F-13** | Audit Logging, Payment Lookup & Admin Reporting | Mohamed | Audit, Payment Processing, feature-owned queries | FR-20 (US-20), FR-25 (US-25), FR-28 (US-28) | — | Must / Could |

---

## F-01: Customer & Agent Onboarding, Verification & Account Control

### 1. Overview
Manages customer registration, verification tier upgrades (`BASIC` vs `VERIFIED`), agent terminal extensions, and account block/unblock lifecycle for support and automated fraud enforcement.

### 2. Traceability
- **Module:** `Accounts and Wallet`
- **Requirements & Stories:** FR-1 (`US-01` — Must), FR-2 (`US-02` — Should), FR-21 (`US-21` — Should)
- **Use Cases:** `UC1` (Register), `UC14` (Block / unblock account), `UC18` (Upgrade customer to verified)
- **Decisions:** #7 (10-minute velocity block auto-expires; support can unblock manually)

### 3. Domain Model & Database Schema
- **Domain Classes & Enums (`class-domain.puml`):**
  - `Customer` (`id: UUID`, `name: String`, `phone: String`, `verificationLevel: VerificationLevel`, `blocked: boolean`, `blockedUntil: Instant`)
  - `Agent` extends `Customer` (`terminalId: String`)
  - `VerificationLevel` (`BASIC`, `VERIFIED`)
- **PostgreSQL Tables (`er.puml`):**
  - `customers` (`id` PK, `name`, `phone` UNIQUE, `verification_level`, `blocked`, `blocked_until`, `created_at`)
  - `agents` (`customer_id` PK/FK -> `customers.id`, `terminal_id` UNIQUE, `active`, `created_at`)

### 4. Business Rules & Acceptance Criteria
- **Registration (`US-01`):** Registering with a new unique `phone` creates a `Customer` with `verificationLevel = BASIC` and automatically provisions a 1-to-1 empty `Wallet` (`EGP`). Duplicate phone numbers are rejected with a clear message.
- **Verification Upgrade (`US-02`):** An Admin can upgrade a `BASIC` customer to `VERIFIED`, raising their daily payment limit from `5,000 EGP` to `30,000 EGP`.
- **Account Blocking (`US-21`):** A Support Employee can block or unblock an account (recording an `AuditLog` with who, when, why). Blocked accounts (or accounts where `blocked_until` is in the future) are rejected during payment attempts until unblocked or the block duration expires.

### 5. Dependencies
- Triggers wallet creation in **F-02** on registration.
- Consumed by **F-07** (`BlockedAccountCheck`, `DailyLimitCheck`) and **F-06** (`Agent`).
- Writes admin/support actions to **F-13** (`AuditLog`).

---

## F-02: Digital Wallet & Immutable Append-Only Ledger

### 1. Overview
Provides each customer with a single EGP digital wallet backed by an immutable, append-only ledger. Balances are never stored or overwritten directly; available and held balances are dynamically computed by summing `ledger_entries`.

### 2. Traceability
- **Module:** `Accounts and Wallet`
- **Requirements & Stories:** FR-3 (`US-03` — Must), FR-4 (`US-04` — Must), FR-5 (`US-05` — Must), Hard Case 4 (`US-29` — Must)
- **Use Cases:** `UC2` (Top up wallet), `UC3` (View balance and history), `UC9` (Hold funds), `UC22` (Release held funds)
- **Non-Functional & Decisions:** NFR-1 (0 double charges), NFR-2 (0 negative balances), Decision #13 (`availableBalance = sum of ledger entries - held amount`), Rounding rule (exact decimal `BigDecimal` / `NUMERIC(19,2)`, never floating point)

### 3. Domain Model & Database Schema
- **Domain Classes & Enums (`class-domain.puml`):**
  - `Wallet` (`id: UUID`, `currency: Currency`)
    - `+ getAvailableBalance(): BigDecimal`
    - `+ getHeldBalance(): BigDecimal`
    - `+ topUp(amount: BigDecimal, ref: String): LedgerEntry`
    - `+ hold(amount: BigDecimal, ref: String): LedgerEntry`
    - `+ releaseHold(amount: BigDecimal, ref: String): LedgerEntry`
    - `+ captureHold(amount: BigDecimal, ref: String): LedgerEntry`
  - `LedgerEntry` (`id: UUID`, `type: LedgerEntryType`, `amount: BigDecimal`, `reference: String`, `createdAt: Instant`)
  - `LedgerEntryType` (`TOP_UP`, `HOLD`, `RELEASE_HOLD`, `DEBIT`, `FEE_INCOME`, `COMMISSION`, `REFUND`)
- **PostgreSQL Tables (`er.puml`):**
  - `wallets` (`id` PK, `customer_id` FK UNIQUE -> `customers.id`, `currency` default `'EGP'`, `created_at`) — **No `balance`, `available_balance`, or `held_balance` columns.**
  - `ledger_entries` (`id` PK, `wallet_id` FK -> `wallets.id`, `payment_id` nullable FK -> `payments.id`, `type`, `amount`, `reference`, `created_at`)

### 4. Business Rules & Acceptance Criteria
- **Balance & History (`US-03`):** Customers can view `availableBalance`, `heldBalance`, and chronological transaction history.
- **Wallet Top-Up (`US-04`):** Valid top-up (simulated card or agent cash) appends a `+amount` `TOP_UP` `LedgerEntry`. Failed card simulation creates no ledger entry.
- **Immutable Append-Only Ledger (`US-05`):** Every money movement creates a new `LedgerEntry`; no balance column is ever mutated in place.
- **Concurrency Safety (`US-29` / Hard Case 4):** Validating available balance and appending a `HOLD` entry execute atomically under a wallet lock so two concurrent payments cannot overdraw the wallet or produce a negative balance.

### 5. Dependencies
- Provisioned by **F-01** (`Customer` owns 1 `Wallet`).
- Invoked by **F-05** (`hold`, `captureHold`), **F-06** (`COMMISSION`), and **F-10** (`releaseHold`, `REFUND`).
- Every ledger movement pairs with **F-13** (`AuditLog`).

---

## F-03: Biller Catalog & Dynamic Service Discovery

### 1. Overview
Maintains the registry of utility billers and their offered services, including dynamic input field schemas (e.g., meter number vs. phone number), per-service amount bounds, and active/disabled visibility.

### 2. Traceability
- **Module:** `Biller Catalog`
- **Requirements & Stories:** FR-6 (`US-06` — Must), FR-7 (`US-07` — Must)
- **Use Cases:** `UC4` (View billers and fields), `UC16` (Manage billers and services)

### 3. Domain Model & Database Schema
- **Domain Classes & Enums (`class-domain.puml`):**
  - `Biller` (`id: UUID`, `code: String`, `name: String`, `protocol: String`, `active: boolean`)
  - `BillerService` (`id: UUID`, `name: String`, `category: ServiceCategory`, `requiredFields: List<String>`, `minAmount: BigDecimal`, `maxAmount: BigDecimal`, `active: boolean`)
  - `ServiceCategory` (`ELECTRICITY`, `WATER`, `MOBILE`, `INTERNET`)
- **PostgreSQL Tables (`er.puml`):**
  - `billers` (`id` PK, `code` UNIQUE, `name`, `protocol`, `active`, `created_at`)
  - `services` (`id` PK, `biller_id` FK -> `billers.id`, `name`, `category`, `required_fields` `JSONB`, `min_amount`, `max_amount`, `active`)

### 4. Business Rules & Acceptance Criteria
- **Admin Management (`US-06`):** Admin can add, edit, and disable billers and services without redeploying. Disabled billers/services do not appear in customer catalog listings and cannot receive payments.
- **Dynamic Input Discovery (`US-07`):** Opening a biller returns its required input fields (e.g., `"meter number"` for `ElectroCo`, `"phone number"` for `TopUpNet`) so clients render/validate inputs dynamically.

### 5. Dependencies
- Consumed by **F-04** (inquiry inputs), **F-05** (service reference on `Payment`), **F-08** (fee strategy matching), and **F-09** (`Biller.protocol` selection).
- Admin changes logged via **F-13** (`AuditLog`).

---

## F-04: Bill Inquiry & Pre-Payment Quote

### 1. Overview
Allows customers to query a biller for the amount due before committing funds, calculating the applicable service fee and presenting a full itemized breakdown (bill amount, fee, total).

### 2. Traceability
- **Module:** `Payment Processing`, `Biller Catalog`, `Biller Integration`, `Fees and Commissions`
- **Requirements & Stories:** FR-8 (`US-08` — Must), NFR-8 (Responsiveness: ElectroCo bill inquiry `< 2s` at p95)
- **Use Cases:** `UC5` (Bill inquiry), `UC8` (Calculate fee — `<<include>>`)
- **Sequence Reference:** Step 2 & Step 3 in `sequence-pay-bill.puml`

### 3. Domain Model & Flow
- **Interfaces & Value Objects (`class-domain.puml`):**
  - `BillerAdapterFactory.getAdapter(biller: Biller): BillerAdapter`
  - `BillerAdapter.inquireBill(service: BillerService, accountReference: String, fields: Map<String, String>): BillInquiryResult`
  - `BillInquiryResult` (`billReference: String`, `customerName: String`, `amount: BigDecimal`, `details: Map<String, String>`)
  - `FeeCalculator.calculateFee(amount: BigDecimal, biller: Biller, service: BillerService): BigDecimal`

### 4. Business Rules & Acceptance Criteria
- **Pre-Payment Breakdown (`US-08`):** Submitting a meter/account reference (e.g., meter `123` owing `350.00 EGP` for ElectroCo) returns bill amount (`350.00`), fee (`2.50`), and `totalAmount` (`352.50`) before the customer confirms payment.
- **No Live Inquiry for Batch Biller:** `NetCo` (Internet, daily batch CSV — deferred/optional Phase 2) does not support live inquiry.

### 5. Dependencies
- Uses **F-03** (`Biller`, `BillerService`), **F-08** (`FeeCalculator`), and **F-09** (`BillerAdapterFactory` / `BillerAdapter`).
- Feeds directly into **F-05** (`confirmPayment`).

---

## F-05: Core Bill Payment Orchestration, State Machine & Idempotency

### 1. Overview
Orchestrates the end-to-end payment lifecycle with strict idempotency protection, an enforced 8-state / 9-transition State Machine, atomic hold/capture accounting, 10-second biller timeout handling, and automated re-query retries for `Unknown` payments.

### 2. Traceability
- **Module:** `Payment Processing`
- **Requirements & Stories:** FR-9 (`US-09` — Must), FR-10 (`US-10` / Hard Case 1 — Must), FR-11 (`US-11` — Must), FR-12 (`US-12` / Hard Case 3 — Must), FR-13 (`US-13` / Hard Case 2 — Must), FR-20 (`US-20` — Must), Hard Case 4 (`US-29` — Must)
- **Use Cases:** `UC6` (Pay a bill), `UC9` (Hold funds), `UC13` (Search payment by reference)
- **Design Patterns:** **State Pattern** (`PaymentStateHandler`), **Command Pattern** (`RetryCommand`)
- **Sequence Reference:** Steps 1–8 in `sequence-pay-bill.puml`

### 3. Domain Model & Database Schema
- **Domain Classes & Interfaces (`class-domain.puml`):**
  - `PaymentOrchestrator` (`initiatePayment(...)`, `processPayment(...)`, `handlePaymentCallback(...)`)
  - `Payment` (`id`, `reference`, `idempotencyKey`, `amount`, `fee`, `totalAmount`, `currentState`, `createdAt`, state methods: `holdFunds()`, `sendToBiller()`, `confirm()`, `fail()`, `markUnknown()`, `reject()`, `refund()`)
  - `PaymentTransition` (`id`, `fromState`, `toState`, `event`, `occurredAt`)
  - `PaymentState` (8 canonical states: `Initiated`, `FundsHeld`, `SentToBiller`, `Completed`, `Failed`, `Unknown`, `Rejected`, `Refunded`)
  - `PaymentStateHandler` + 8 concrete state handlers (`InitiatedStateHandler` ... `RefundedStateHandler`)
  - `RetryCommand` (`paymentId`, `attemptCount`, `execute()`) & `RetryPolicy` (`maxAttempts = 3`, `retryDelays = [1m, 5m, 15m]`)
- **PostgreSQL Tables (`er.puml`):**
  - `payments` (`id` PK, `customer_id` FK, `wallet_id` FK, `service_id` FK, `agent_id` nullable FK, `reference` UNIQUE NOT NULL, `idempotency_key` UNIQUE NOT NULL, `amount`, `fee`, `total_amount`, `current_state`, `retry_count`, `created_at`, `updated_at`)
  - `payment_transitions` (`id` PK, `payment_id` FK -> `payments.id`, `from_state`, `to_state`, `event`, `occurred_at`)

### 4. Canonical Payment State Machine (`state-payment.puml`)
**Allowed Transitions (Exactly 9):**
1. `Initiated` -> `FundsHeld` (`holdFunds`: fraud checks pass & wallet has sufficient funds)
2. `Initiated` -> `Rejected` (`reject`: fraud check fails or funds insufficient) — **Final**
3. `FundsHeld` -> `SentToBiller` (`sendToBiller`: request sent to biller)
4. `SentToBiller` -> `Completed` (`confirm`: biller confirms) — **Final**
5. `SentToBiller` -> `Failed` (`fail`: biller refuses)
6. `SentToBiller` -> `Unknown` (`markUnknown`: no answer within 10-second timeout)
7. `Unknown` -> `Completed` (`confirm`: biller later confirms via callback, retry, or settlement file) — **Final**
8. `Unknown` -> `Failed` (`fail`: biller later refuses or reconciliation finds no payment)
9. `Failed` -> `Refunded` (`refund`: hold released to wallet) — **Final**

### 5. Business Rules & Acceptance Criteria
- **Idempotency (`US-10` / Hard Case 1):** Submitting a duplicate request with an existing `idempotencyKey` creates no new payment, does not re-charge or call the biller again, and returns the original `Payment` result.
- **Timeout & Unknown Handling (`US-13` / Hard Case 2):** Live billers have a `10-second` timeout. On timeout, payment transitions to `Unknown`, funds remain `HOLD` in the wallet, customer is informed it is being processed, and `RetryCommand` re-queries status up to 3 times at `1`, `5`, and `15` minutes (configurable via `RetryPolicy`) before deferring to nightly reconciliation.
- **Completion Accounting:** On `Completed`, `Wallet.captureHold` records a `DEBIT` entry, `FEE_INCOME` is recorded, `AuditLog` is written, and `NotificationEventListener.onPaymentCompleted` is fired.
- **History Lookup (`US-20`):** Searching by `reference` returns the payment and every timestamped `PaymentTransition`.

### 6. Dependencies
- Coordinates **F-02** (`Wallet`), **F-07** (`FraudCheckHandler`), **F-08** (`FeeCalculator`), **F-09** (`BillerAdapter`), **F-06** (`CommissionCalculator`), **F-10** (refunds), **F-11** (`PaymentEventListener`), and **F-13** (`AuditLog`).

---

## F-06: Agent-Assisted Payments & Commission Accounting

### 1. Overview
Enables PayLink terminal agents to execute bill payments on behalf of customers and earn a configurable commission percentage (40% of the service fee) credited to the agent's wallet upon payment completion.

### 2. Traceability
- **Module:** `Payment Processing`, `Fees and Commissions`, `Accounts and Wallet`
- **Requirements & Stories:** FR-17 (`US-17` — Should)
- **Use Cases:** `UC11` (Pay on behalf of customer — `<<include>>` `UC6` Pay a bill)
- **Decisions:** #10 (0-fee promotion yields 40% of 0 = 0 commission), #14 (Customer wallet is charged; agent receives commission)

### 3. Domain Model & Database Schema
- **Domain Classes (`class-domain.puml`):**
  - `Agent` (`terminalId: String`)
  - `CommissionCalculator` (`config: FeeAndLimitConfig`, `calculateCommission(serviceFee: BigDecimal): BigDecimal`, `creditOnCompletion(payment: Payment, agent: Agent): LedgerEntry`)
  - `Payment` optional association `0..1` to `Agent`
- **PostgreSQL Tables (`er.puml`):**
  - `agents` (`customer_id` PK/FK, `terminal_id`, `active`)
  - `payments.agent_id` (nullable FK -> `agents.customer_id`)
  - `fee_and_limit_config.commission_rate` (`NUMERIC(5,4)`, default `0.4000`)
  - `ledger_entries` (`type = 'COMMISSION'`)

### 4. Business Rules & Acceptance Criteria
- **Commission Calculation (`US-17`):** When an agent processes a payment (e.g., fee `2.50 EGP`) and it reaches `Completed`, `40%` (`1.00 EGP`) is credited to the agent's `Wallet` as a `COMMISSION` `LedgerEntry`.
- **Failure & Promotion Rules:** If the payment ends in `Failed`/`Rejected`/`Refunded`, no commission is credited. During a 0-fee promotion, commission is `0.00 EGP`.

### 5. Dependencies
- Extends **F-01** (`Agent`) and **F-05** (`PaymentOrchestrator`).
- Reads `commissionRate` from **F-08** (`FeeAndLimitConfig`) and credits **F-02** (`Wallet`).

---

## F-07: Fraud Checks & Risk Rules Engine

### 1. Overview
Enforces pre-hold security, spending limits, and velocity controls on every payment attempt using a composable Chain of Responsibility pipeline driven by runtime configuration.

### 2. Traceability
- **Module:** `Fraud Checks`
- **Requirements & Stories:** FR-18 (`US-18` — Must), FR-19 (`US-19` — Should), FR-21 (`US-21` — Should)
- **Use Cases:** `UC7` (Check fraud rules — `<<include>>` of `UC6`)
- **Design Pattern:** **Chain of Responsibility** (`FraudCheckHandler`)
- **Decisions:** #1 (Daily limit counts bill amount only, fee excluded), #2 (Calendar day, `Africa/Cairo` timezone), #4 (Held/`Unknown` payments count toward daily limit until `Failed`/`Refunded`), #5 (Min/max 5–10,000 applies to bill amount), #6 (Velocity counts all payment attempts including rejected), #7 (10-minute block ends automatically; support can unblock manually)

### 3. Domain Model & Database Schema
- **Domain Classes (`class-domain.puml`):**
  - `FraudCheckHandler` (abstract, `setNext(...)`, `check(payment, customer, wallet): FraudCheckResult`)
  - Concrete handlers (exact chain order in `sequence-pay-bill.puml`):
    1. `BlockedAccountCheck`
    2. `SinglePaymentLimitCheck` (`config: FeeAndLimitConfig`)
    3. `DailyLimitCheck` (`config: FeeAndLimitConfig`)
    4. `VelocityCheck` (`config: FeeAndLimitConfig`)
  - `FraudCheckResult` (`allowed: boolean`, `reason: String`)
- **PostgreSQL Tables (`er.puml`):**
  - Reads `customers` (`blocked`, `blocked_until`, `verification_level`), `payments` (historical attempts/amounts), and `fee_and_limit_config` (`basic_daily_limit`, `verified_daily_limit`, `min_single_payment_amount`, `max_single_payment_amount`, `velocity_payment_threshold`, `velocity_window_seconds`, `velocity_block_minutes`).

### 4. Business Rules & Acceptance Criteria
- **Blocked Account Check (`US-21`):** Rejects payment (`Initiated -> Rejected`) if customer is blocked or `blockedUntil` is active.
- **Single Payment Limit (`US-18`):** Rejects bill amounts `< 5.00 EGP` or `> 10,000.00 EGP` with a clear reason.
- **Daily Limit (`US-18`):** Checks cumulative daily bill amounts (`Africa/Cairo` calendar day, including held/`Unknown` payments, excluding fees) against `5,000 EGP` (`BASIC`) or `30,000 EGP` (`VERIFIED`).
- **Velocity Check (`US-19`):** Given more than `5` payment attempts within any `60-second` window (counting all attempts including rejected), the 6th attempt is rejected and the customer account is blocked for `10 minutes`.

### 5. Dependencies
- Executed by **F-05** (`PaymentOrchestrator`) before `Wallet.hold()`.
- Reads limits from **F-08** (`FeeAndLimitConfig`) and updates/reads block state in **F-01** (`Customer`).

---

## F-08: Dynamic Fees, Promotions & Runtime Configuration

### 1. Overview
Computes service fees using pluggable pricing strategies (fixed, percentage, tiered, promotional) and exposes runtime-editable configuration for fees, commissions, limits, and velocity thresholds without requiring application redeployment.

### 2. Traceability
- **Module:** `Fees and Commissions`
- **Requirements & Stories:** FR-16 (`US-16` — Must), FR-24 (`US-24` — Should)
- **Use Cases:** `UC8` (Calculate fee), `UC17` (Edit fees and limits)
- **Design Pattern:** **Strategy Pattern** (`FeeStrategy`)
- **Decisions:** #8 (Tiered internet fee `<= 200.00` inclusive pays `2 EGP`, `> 200` pays `4 EGP`), #9 (1.5% fee rounded exact decimal, 2 decimal places, `HALF_UP`, minimum `1 EGP`), #10 (0 commission during 0-fee promotion)

### 3. Domain Model & Database Schema
- **Domain Classes & Enums (`class-domain.puml`):**
  - `FeeCalculator` (`config: FeeAndLimitConfig`, `selectStrategy(biller, service): FeeStrategy`, `calculateFee(amount, biller, service): BigDecimal`)
  - `FeeStrategy` (`calculateFee(amount: BigDecimal): BigDecimal`)
  - Concrete Strategies: `FixedFeeStrategy`, `PercentageFeeStrategy`, `TieredFeeStrategy`, `PromotionFeeStrategy`
  - `FeeRule` (`strategyType`, `billerCode`, `serviceCategory`, `parameters`, `enabled`)
  - `FeeStrategyType` (`FIXED`, `PERCENTAGE`, `TIERED`, `PROMOTION`)
  - `FeeAndLimitConfig` (all limits, fee rules, commission rate, velocity config, promotion biller code & active start/end timestamps, `updatedAt`)
- **PostgreSQL Tables (`er.puml`):**
  - `fee_and_limit_config` (`id` PK, `basic_daily_limit`, `verified_daily_limit`, `min_single_payment_amount`, `max_single_payment_amount`, `commission_rate`, `velocity_payment_threshold`, `velocity_window_seconds`, `velocity_block_minutes`, `promotion_biller_code`, `active_promotion_start`, `active_promotion_end`, `updated_at`)
  - `fee_rules` (`id` PK, `config_id` FK, `strategy_type`, `biller_code`, `service_category`, `parameters` `JSONB`, `enabled`)

### 4. Business Rules & Acceptance Criteria
- **Category Fee Rules (`US-16`):**
  - `ELECTRICITY` / `WATER`: Fixed `2.50 EGP`.
  - `MOBILE` (top-up): `1.5%` of amount (`HALF_UP` to 2 decimal places), minimum `1.00 EGP`.
  - `INTERNET`: Tiered — `2.00 EGP` for `<= 200.00 EGP`, `4.00 EGP` for `> 200.00 EGP`.
- **Promotions (`US-16`):** When current timestamp falls within `[active_promotion_start, active_promotion_end]` for `promotion_biller_code`, `PromotionFeeStrategy` overrides and returns `0.00 EGP`; outside those dates normal rules apply.
- **Runtime Updates (`US-24`):** Admin updates to fees or limits take effect immediately on the next inquiry/payment with zero restart, and are logged in `AuditLog`.

### 5. Dependencies
- Used by **F-04** (bill quote), **F-05** (payment total), **F-06** (commission rate), and **F-07** (fraud limits/velocity config).
- Admin edits recorded in **F-13** (`AuditLog`).

---

## F-09: Multi-Protocol Biller Integration & Async Callbacks

### 1. Overview
Isolates external biller communication protocols (REST/JSON, SOAP/XML, Async REST + Webhook Callbacks, Batch CSV) behind a uniform domain interface (`BillerAdapter`), ensuring biller changes or outages remain strictly contained within this module.

### 2. Traceability
- **Module:** `Biller Integration`
- **Requirements & Stories:** FR-14 (`US-14` / Hard Case 6 — Must), FR-15 (`US-15` — Must), Hard Case 8 (`US-30` — Must), NFR-4 (Resilience), NFR-5 (Modifiability)
- **Use Cases:** `UC21` (Handle biller callback)
- **Design Patterns:** **Adapter Pattern** (`BillerAdapter`), **Factory Pattern** (`BillerAdapterFactory`), **Dependency Inversion Principle** (domain defines `BillerAdapter`; this module implements it)
- **Decisions:** #12 (`NetCo` is Optional / Deferred to Phase 2; `NetCoAdapter` exists in domain for future batch CSV integration)
- **Phase 2 Change Request:** ElectroCo API v2 (field names change, amounts in piasters, signed requests) must be absorbed solely inside `ElectroCoAdapter`.

### 3. Domain Model & Database Schema
- **Domain Classes & Interfaces (`class-domain.puml`):**
  - `BillerAdapter` (`inquireBill(...)`, `payBill(payment)`, `queryStatus(reference)`)
  - `BillerAdapterFactory` (`getAdapter(biller): BillerAdapter`)
  - Concrete Adapters: `ElectroCoAdapter` (REST/JSON), `AquaCoAdapter` (SOAP/XML), `TopUpNetAdapter` (Async REST + `handleCallback(BillerCallback)`), `NetCoAdapter` (Batch CSV)
  - Value Objects: `BillInquiryResult`, `BillerPaymentResult`, `BillerCallback`
- **PostgreSQL Tables (`er.puml`):** Reads `billers` (`protocol`, `code`, `active`); updates/queries via `payments` (`reference`, `current_state`).

### 4. Business Rules & Acceptance Criteria
- **Protocol Isolation (`US-15`, `US-30` / Hard Case 8):** `ElectroCo` (REST/JSON, fast `< 1s`), `AquaCo` (SOAP/XML, `2–4s`, rejects payments exceeding bill amount), and `TopUpNet` (Async REST, returns `"accepted"` then calls back `"success"` or `"failed"`) operate via dedicated adapters. Adding a new biller or updating `ElectroCo` to API v2 touches zero files outside `Biller Integration` + config.
- **Fault Isolation (NFR-4):** If `ElectroCo` is down or timing out (`> 10s`), `AquaCo` and `TopUpNet` payments continue to succeed normally.
- **Idempotent Callbacks (`US-14` / Hard Case 6):** Duplicate `"success"` callbacks from `TopUpNet` for an already finalized payment complete the payment once and ignore + log subsequent duplicates.

### 5. Dependencies
- Implements `BillerAdapter` defined for **F-04** and **F-05**.
- Triggers `PaymentOrchestrator.handlePaymentCallback(...)` in **F-05** when `TopUpNet` delivers async results.

---

## F-10: Failure Refunds, Hold Release & Unknown Payment Guard

### 1. Overview
Ensures safe, ledger-backed release of reserved funds when a biller refuses a payment or reconciliation confirms failure, while strictly preventing automatic refunds on unresolved `Unknown` payments. Includes the Phase 2 optional workflow for customer-requested refunds on `Completed` payments.

### 2. Traceability
- **Module:** `Payment Processing`, `Accounts and Wallet`
- **Requirements & Stories:** FR-12 (`US-12` / Hard Case 3 — Must), FR-13 / Sec 2.5 (`US-31` — Must), FR-27 (`US-27` — Could / Phase 2)
- **Use Cases:** `UC12` (Request refund), `UC15` (Approve refund — `<<extend>>`), `UC22` (Release held funds — `<<include>>`)
- **Decisions:** #3 (Fee is released with the hold on failed payment; customer pays no fee), #11 (On completed-payment refund in Phase 2, full refund including fee + agent commission reversed)
- **Sequence Reference:** `sequence-refund-failed.puml` (Scenarios 1 & 2)

### 3. Domain Flow & Database Schema
- **Domain Operations (`class-domain.puml` & `sequence-refund-failed.puml`):**
  - `Payment.fail()` (`SentToBiller -> Failed` or `Unknown -> Failed`)
  - `Wallet.releaseHold(totalAmount, reference)` -> creates `RELEASE_HOLD` `LedgerEntry`
  - `Payment.refund()` (`Failed -> Refunded`)
  - `UnknownStateHandler` rejects any direct `Unknown -> Refunded` transition
- **PostgreSQL Tables (`er.puml`):** `payments`, `payment_transitions`, `ledger_entries` (`RELEASE_HOLD`, `REFUND`), `audit_logs`.

### 4. Business Rules & Acceptance Criteria
- **Direct Biller Refusal (`US-12` / Hard Case 3):** When a biller refuses (e.g., AquaCo `"amount exceeds bill amount"`), payment moves `SentToBiller -> Failed`, full `totalAmount` (bill + fee) is released via a `RELEASE_HOLD` `LedgerEntry`, `AuditLog` is recorded, payment moves `Failed -> Refunded`, and SMS + Push notification with the clear refusal reason is sent.
- **Unknown Payment Guard (`US-31`):** Payments in `Unknown` **never** refund automatically. Funds stay held until retries, callbacks, or nightly reconciliation resolve the state to either `Completed` (`captureHold` -> `DEBIT`) or `Failed` (`releaseHold` -> `Refunded`).
- **Phase 2 Extension — Completed Payment Refund (`US-27` — Could):** Customer requests a refund for a `Completed` payment -> awaits Support approval -> full `totalAmount` (including fee) is refunded via `REFUND` ledger entry and any agent `COMMISSION` is reversed. Explicitly scoped to Phase 2 and does not modify Phase 1's 8-state/9-transition model where `Completed` is final.

### 5. Dependencies
- Driven by **F-05** (`PaymentOrchestrator`), **F-09** (biller refusal/callback), and **F-12** (reconciliation resolution).
- Mutates ledger in **F-02**, logs to **F-13**, and notifies via **F-11**.

---

## F-11: Decoupled Customer Notifications & Retry Queue

### 1. Overview
Dispatches SMS, Push, and Email notifications reactively when payments reach terminal/notifiable outcomes (`Completed` or `Failed`/`Refunded`), using retry commands so third-party notification outages never break core payment completion.

### 2. Traceability
- **Module:** `Notifications`
- **Requirements & Stories:** FR-22 (`US-22` — Must), FR-23 (`US-23` / Hard Case 5 — Should)
- **Use Cases:** `UC10` (Send notification)
- **Design Patterns:** **Observer Pattern** (`PaymentEventListener`, `NotificationEventListener`), **Command Pattern** (`NotificationRetryCommand`)
- **Architecture Evolution:** In-process `ApplicationEventPublisher` in Phase 1 -> Message Broker (RabbitMQ/Kafka) + Transactional Outbox (`outbox_events`) in Phase 2 (`architecture.md`).

### 3. Domain Model & Database Schema
- **Domain Classes & Enums (`class-domain.puml`):**
  - `PaymentEventListener` (`onPaymentCompleted(payment)`, `onPaymentFailed(payment)`)
  - `NotificationEventListener` implements `PaymentEventListener`
  - `Notification` (`id`, `channel: NotificationChannel`, `recipient`, `template`, `status: NotificationStatus`, `retryCount`)
  - `NotificationChannel` (`SMS`, `EMAIL`, `PUSH`)
  - `NotificationStatus` (`PENDING`, `SENT`, `UNDELIVERED`)
  - `NotificationRetryCommand` (`notificationId`, `attemptCount`, `execute(notification)`) & `NotificationRetryPolicy` (`maxRetries = 3`, `retryDelays`)
- **PostgreSQL Tables (`er.puml`):**
  - `notifications` (`id` PK, `customer_id` FK -> `customers.id`, `payment_id` FK -> `payments.id`, `channel`, `recipient`, `template`, `status`, `retry_count`, `created_at`)

### 4. Business Rules & Acceptance Criteria
- **Outcome Alerts (`US-22`):** Whenever a payment reaches `Completed` or `Failed` (including hold release / `Refunded`), the customer receives both an `SMS` and a `PUSH` notification with status and clear reason/receipt.
- **Fault-Tolerant Retries (`US-23` / Hard Case 5):** If the SMS/notification provider is down, the payment still stays `Completed` (or `Refunded`); the notification is retried up to `3` times via `NotificationRetryCommand` before transitioning to `UNDELIVERED`.

### 5. Dependencies
- Observes payment events emitted by **F-05** (`PaymentOrchestrator`) and **F-10** (refund/failure paths).
- Resolves customer contact details from **F-01** (`Customer`).

---

## F-12: Nightly Settlement & Reconciliation

### 1. Overview
Ingests daily biller settlement files, matches records against PayLink's payment database, resolves lingering `Unknown` payments, and generates discrepancy reports for support review.

### 2. Traceability
- **Module:** `Reconciliation`
- **Requirements & Stories:** FR-26 (`US-26` — Should), Hard Case 7
- **Use Cases:** `UC20` (Reconcile settlement file)
- **Architecture Evolution:** Evolves in Phase 2 to event-driven / broker-triggered processing (`architecture.md`).

### 3. Domain Model & Database Schema
- **Domain Classes & Enums (`class-domain.puml`):**
  - `ReconciliationService` (`reconcile(payments: List<Payment>, settlementFile: SettlementFile): ReconciliationReport`)
  - `SettlementFile` (`id`, `billerCode`, `settlementDate`, `records`)
  - `SettlementRecord` (`billerReference`, `paymentReference`, `amount`, `settlementStatus: SettlementStatus`)
  - `SettlementStatus` (`PAID`, `FAILED`, `PENDING`)
  - `ReconciliationReport` (`id`, `generatedAt`, `matchedCount`, `unmatchedCount`, `discrepancyCount`)
  - `ReconciliationDiscrepancy` (`id`, `paymentReference`, `settlementReference`, `payLinkState`, `settlementState`, `description`)
- **PostgreSQL Tables (`er.puml`):**
  - `settlement_files` (`id` PK, `biller_id` FK -> `billers.id`, `settlement_date`, `uploaded_at`)
  - `settlement_records` (`id` PK, `settlement_file_id` FK, `biller_reference`, `payment_reference`, `amount`, `settlement_status`)
  - `reconciliation_reports` (`id` PK, `settlement_file_id` FK, `generated_at`, `matched_count`, `unmatched_count`, `discrepancy_count`)
  - `reconciliation_discrepancies` (`id` PK, `report_id` FK, `payment_id` nullable FK, `payment_reference`, `settlement_reference`, `paylink_state`, `settlement_state`, `description`)

### 4. Business Rules & Acceptance Criteria
- **Nightly Comparison (`US-26`):** Compares every record in a biller's `SettlementFile` against PayLink `payments` and produces counts of matched, unmatched, and discrepant items.
- **Unknown Resolution:** If an `Unknown` payment appears as `PAID` in the settlement file, it transitions `Unknown -> Completed` (`captureHold`). If no payment exists in the file (or status is `FAILED`), it transitions `Unknown -> Failed` -> `Refunded` (`releaseHold`).
- **Discrepancy Flagging (Hard Case 7):** If the settlement file lists a payment as paid/settled while PayLink has it recorded as `Failed`, a `ReconciliationDiscrepancy` record is created and flagged in the report for Support investigation.

### 5. Dependencies
- Reads/resolves payments in **F-05** and triggers hold capture/release in **F-02** / **F-10** and notifications in **F-11**.

---

## F-13: Audit Logging, Payment Lookup & Admin Reporting

### 1. Overview
Provides complete regulatory auditability for every financial movement and privileged operation, enables Support employees to trace any payment by reference, and gives Admins daily operational/financial totals.

### 2. Traceability
- **Module:** `Accounts and Wallet` (`AuditLog`), `Payment Processing` (lookup & reporting)
- **Requirements & Stories:** FR-20 (`US-20` — Must), FR-25 (`US-25` — Must), FR-28 (`US-28` — Could), NFR-6 (Auditability: `100%` of money movements have an audit record)
- **Use Cases:** `UC13` (Search payment by reference), `UC19` (View daily totals)

### 3. Domain Model & Database Schema
- **Domain Classes (`class-domain.puml`):**
  - `AuditLog` (`id`, `actorId`, `actorRole` [`CUSTOMER`, `AGENT`, `SUPPORT`, `ADMIN`], `action`, `targetEntity`, `reason`, `createdAt`)
- **PostgreSQL Tables (`er.puml`):**
  - `audit_logs` (`id` PK, `actor_id`, `actor_role`, `action`, `target_entity`, `target_id` nullable, `reason`, `created_at`)
  - Queries across `payments`, `payment_transitions`, `ledger_entries`, `billers`

### 4. Business Rules & Acceptance Criteria
- **Mandatory Audit Trail (`US-25` / NFR-6):** Every `LedgerEntry` (`TOP_UP`, `HOLD`, `RELEASE_HOLD`, `DEBIT`, `FEE_INCOME`, `COMMISSION`, `REFUND`) and every Admin/Support action (biller updates, fee/limit config edits, verification upgrades, account blocks/unblocks, refund approvals) creates an `AuditLog` entry recording who, when, and why (`count(ledger_entries) <= count(audit_logs)` with 100% money movement coverage).
- **Support Payment Search (`US-20`):** Support can search by unique payment `reference` and view full payment details alongside every chronological `PaymentTransition`.
- **Admin Daily Totals (`US-28` — Could):** Admin dashboard displays daily aggregate metrics: total payments, total fees earned (`FEE_INCOME`), total commissions paid (`COMMISSION`), and failure counts grouped per biller.

### 5. Dependencies
- Cross-cutting feature invoked by **F-01**, **F-02**, **F-03**, **F-05**, **F-06**, **F-08**, and **F-10**.

---

## Cross-Cutting Architectural & Technical Constraints (Applies to All Features)

- **Clean Architecture Dependency Rule (`architecture.md`):** Domain entities (`Payment`, `Wallet`, `LedgerEntry`, `FeeRule`, etc.) are pure Java 21 POJOs/Records with zero dependencies on Spring Boot, Web MVC, or JPA annotations. Outer layers adapt and persist domain contracts.
- **API & Documentation (`Student Brief Sec 3.4`):** At least 20 REST endpoints documented with OpenAPI, plus asynchronous flows (in-process events in Phase 1, broker + transactional outbox in Phase 2).
- **Money Precision (`Sec 2.6`):** All monetary quantities use exact decimal (`BigDecimal` in Java, `NUMERIC(19,2)` in PostgreSQL).
- **Quality & CI/CD Gates (`requirements.md` & `Student Brief`):**
  - `>= 70%` line coverage on domain logic enforced in GitHub Actions CI.
  - Dedicated automated tests for all **8 Hard Cases** (`US-10`, `US-13`, `US-12`, `US-29`, `US-23`, `US-14`, `US-26`, `US-30`).
  - Performance target (NFR-3): `100 payments/second` sustained for `1 minute` against mock billers.
  - Local container orchestration via `docker-compose.yml` (`postgres`, `backend`, `frontend`, plus mock billers / broker in Phase 2).

## F-03, F-06, F-09 and F-12 implementation notes

### F-03 — Biller catalog

The catalog is persisted through JPA entities in `billercatalog/infrastructure/persistence` and exposed at:

- `GET /api/billers`
- `GET /api/billers/{code}`
- `GET /api/billers/{code}/services` (returns each service's `requiredFields` schema)
- `POST|PUT|DELETE /api/admin/billers...` and service endpoints for catalog administration.

Disabling a biller also disables its services. Catalog mutations write `audit_logs` entries. The admin endpoints are gated by `X-Admin-Key`; set `PAYLINK_ADMIN_API_KEY` before using them. This is a deployment gate, not a replacement for the planned user identity/role authorization provider.

### F-06 — Agent commissions

`CommissionCalculator` applies the configured decimal commission rate (default 0.4000) and only creates a commission entry for an active agent and a `Completed` payment. `CommissionAccountingService` persists the movement against the agent's wallet (resolved through `agents.customer_id` → `wallets.customer_id`) and the payment ID. The callback flow invokes it after a completed TopUpNet payment. A partial unique index on commission reference prevents duplicate commission ledger rows. Other synchronous payment-completion paths must invoke this same application service when the payment orchestration implementation is completed.

### F-09 — Biller adapters and callbacks

`BillerAdapterFactoryImpl` selects a provider adapter by normalized biller code, with protocol fallback. ElectroCo uses REST/JSON, AquaCo uses SOAP/XML with external-entity parsing disabled, and TopUpNet uses asynchronous REST and reports acceptance as `SentToBiller` until a callback arrives. HTTP connect/read timeouts are bounded (3s/10s). Provider endpoints and the TopUpNet callback HMAC secret are environment-configured; no provider credentials are committed. TopUpNet callback signatures are HMAC-SHA256 over `paymentReference:STATE`, supplied in `X-TopUpNet-Signature`. Callback receipts are unique by biller, payment reference, and state.

Provider-specific request/response field contracts must be aligned with the real biller API documentation before production use. NetCo remains intentionally deferred to Phase 2.

### F-12 — Settlement reconciliation

`POST /api/admin/settlements/{billerCode}?settlementDate=YYYY-MM-DD` accepts a multipart CSV file with columns `biller_reference,payment_reference,amount,status` (`PAID`, `FAILED`, `PENDING`). It persists the file, rows, report, and discrepancies. Matching checks payment reference, amount, and state; a settlement PAID row against a PayLink Failed payment is recorded as a discrepancy. A nightly scheduler (default 02:00 server time) also scans `/app/settlements` for files named `BILLERCODE_yyyy-MM-dd.csv`, then moves successfully processed files into a `processed/` subdirectory. Docker mounts `./settlements` at that inbox.

Unknown-payment capture/release/refund orchestration remains coupled to the unfinished F-05/F-02/F-10 application services in this repository and is deliberately not simulated by the import operation.

### Docker configuration

The existing Compose topology is unchanged. Supply `PAYLINK_ADMIN_API_KEY`, `ELECTROCO_BASE_URL`, `AQUACO_SOAP_ENDPOINT`, `TOPUPNET_BASE_URL`, and `TOPUPNET_CALLBACK_SECRET` through the shell or a local `.env` file. The application starts without external provider endpoints configured, but biller calls and admin routes fail closed until their required configuration is supplied.
