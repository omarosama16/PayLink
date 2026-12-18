# PayLink Phase 2 Final Report

**Project:** PayLink bill payment and digital wallet

**Purpose:** A database-backed bill-payment system with wallet, mock billers, operator dashboard, and automated verification.

**Technology:** Java 21, Spring Boot, PostgreSQL, Flyway, RabbitMQ, Next.js, Docker Compose, and GitHub Actions.

**API reference:** OpenAPI JSON at `/v3/api-docs`; Swagger UI at `/swagger-ui.html` while the backend is running.

## 1. Executive summary

PayLink lets a customer manage wallet funds, find a bill, review the fee, and pay through a mock biller. The system also supports agent cash top-ups, account and payment support operations, fee configuration, commission accounting, fraud and spending limits, notification retries, refund review, audit history, and settlement reconciliation.

The backend uses a modular monolith with PostgreSQL as its durable source of truth. Wallet movements are recorded as ledger entries. The payment service coordinates the critical path and integrates billers through adapters. After a payment transaction commits, RabbitMQ delivers its outcome independently to Notifications and Reconciliation.

The project contains ElectroCo, AquaCo, and TopUpNet mock integrations. ElectroCo's v2 request is a project-defined mock contract based on the change request; no production ElectroCo endpoint or credentials are included. Docker Compose configures PostgreSQL, RabbitMQ, backend, and frontend. The repository also contains a multi-page English operations dashboard.

## 2. System scope and module responsibilities

| Module | Responsibility | Main evidence |
| --- | --- | --- |
| Customer and wallet | Customer/agent identity, wallet provisioning, top-up and transfer, ledger history, available and held balances | `backend/src/main/java/com/paylink/backend/features/customer/`; `features/wallet/` |
| Biller catalog and inquiry | Biller/service configuration and bill amount inquiry before payment | `features/billercatalog/`; `features/billinquiry/` |
| Payment processing | Payment states, idempotency, fraud checks, wallet holds/capture, biller invocation | `features/paymentprocessing/`; `features/fraudchecks/` |
| Biller integration | Protocol-specific adapters and callbacks for ElectroCo, AquaCo, TopUpNet, and NetCo batch | `features/billerintegration/` |
| Fees and commissions | Fixed, percentage, tiered, promotional fees and agent commissions | `features/feeconfig/`; `features/agentcommission/` |
| Refund and audit | Refund review, ledger reversal, commission reversal, and audit records | `features/refund/`; `features/audit/` |
| Notifications and reconciliation | Payment outcome consumers, delivery retries, settlement imports, discrepancy reports | `features/notifications/`; `features/reconciliation/`; `shared/messaging/` |

Database changes are versioned with Flyway. PostgreSQL owns customer, catalog, payment, ledger, fee, notification, audit, and settlement records. RabbitMQ carries payment outcome events to separate durable queues; it is not the financial source of truth.

## 3. Architecture and key decisions

### Modular monolith for the payment core

Payment, wallet ledger, commission, and audit updates need transactional consistency. Keeping these modules in one Spring Boot application and relational database allows the critical payment workflow to use transactions and row/advisory locks without distributed saga coordination. Feature packages and application contracts define ownership boundaries while keeping deployment straightforward.

Microservices would permit independent scaling, but add network failure modes and distributed coordination to wallet holds, payment state, commission, and audit. An unstructured monolith was also rejected because direct access to other modules' internal data would make changes harder to isolate. See [ADR-01](adr/ADR-01-modular-monolith-vs-microservices.md).

### Event-driven side effects

Payment outcome events are published after the database transaction commits. In the RabbitMQ Compose profile, a topic exchange routes messages to independent Notifications and Reconciliation queues. A notification outage therefore does not roll back a completed payment. A profile-gated in-process listener supports test setups without RabbitMQ. See [ADR-02](adr/ADR-02-event-driven-notifications-and-reconciliation.md) for options and the remaining publish-after-commit delivery window.

### Data ownership and ledger

Each feature owns its persistence tables and exposes behavior through application services or ports. Wallets do not store a mutable available balance: immutable ledger entries represent top-ups, holds, releases, debits, fee income, commissions, and reversals. This avoids competing balance values and gives an auditable movement history. The trade-off is that balance reads aggregate ledger entries. See [ADR-03](adr/ADR-03-data-ownership-and-append-only-ledger.md).

The one-page assessment of performance, availability, and modifiability is in [Architecture Quality Analysis](design/quality-analysis.md). The 100-payments-per-second workload is a target, not a measured result; the requirements audit marks it unmeasured.

## 4. Payment and financial correctness

The normal flow is: authorize the caller; validate the biller, service, amount, and idempotency key; run fraud and limit checks; place a wallet hold; call the selected adapter; then capture funds on confirmation or release the hold on definitive failure. A timeout becomes `Unknown`: funds remain held until a retry, callback, or reconciliation outcome resolves the payment. The final payment outcome is published after commit.

- **Idempotency:** repeated requests with the same key resolve to the original payment rather than charging twice.
- **Concurrent wallet use:** wallet row locks and advisory locks serialize balance-sensitive operations and limit evaluation.
- **State validity:** domain handlers guard the eight payment states and permitted transitions; duplicate terminal callbacks are idempotent.
- **Money representation:** fee and ledger calculations use `BigDecimal`; monetary movements are recorded in the ledger.
- **Refund consistency:** an approved refund records its ledger movement and reverses fee/commission entries where applicable.
- **External failures:** biller timeouts become `Unknown`; notification failures are retried without changing a completed payment.

These safeguards are tested against local mock billers. They do not establish production uptime or a live biller connection.

## 5. Test evidence and hard cases

The automated test suite combines domain unit tests with Spring/PostgreSQL integration tests. The following maps the eight requirements cases to expected behavior and test evidence.

| Hard case | Expected behavior | Test evidence |
| --- | --- | --- |
| Duplicate payment request | Same key returns original payment and does not charge twice | Payment integration tests |
| Slow/no biller response | Timeout becomes `Unknown`; funds stay held and retry is scheduled | Payment hard-case integration tests |
| Definitive biller refusal | Payment fails, hold is released, failure notification is queued | Payment/refund integration tests |
| Concurrent spend against one wallet | Only affordable payment succeeds; balance cannot become negative | PostgreSQL concurrency integration test |
| Notification provider unavailable | Payment remains completed; retries eventually mark delivery undelivered | Notification and payment integration tests |
| Duplicate asynchronous callback | Repeated completion callback is ignored and audited | TopUpNet callback integration test |
| Settlement disagrees with payment state | Reconciliation reports discrepancy for operator review | Reconciliation integration test |
| Add a biller adapter | Adapter discovery works without changing payment processing | Adapter factory test |

### Coverage

The JaCoCo report available in this workspace shows **437 covered lines out of 463 feature-domain lines (94.4%)**, above the configured 70% feature-domain threshold. The CI summary uses a broader scope that also includes biller adapters, so its percentage is not directly comparable to the domain-only gate. GitHub Actions uploads the HTML report as the `backend-coverage` artifact.

The 100 requests/second workload has not been measured; no throughput result is claimed.

### TDD evidence

Tests and a CI coverage gate exist, but the current commit history does not clearly demonstrate a failing test first, implementation second, and cleanup third for at least three features. This report does not claim the requested red-green-refactor commit evidence. This is an evidence gap, separate from the current test suite.

## 6. Design patterns

The [Design Patterns Catalogue](design/design-patterns.md) documents six patterns and includes the problem, pre-refactor approach, AI prompt/answer summary, critique, final design, and source-folder mapping.

| Pattern | Applied purpose | Main source area |
| --- | --- | --- |
| State | Enforce legal payment transitions and safe duplicate outcomes | `features/paymentprocessing/domain/` |
| Adapter + Factory | Hide biller protocols behind a stable interface | `features/billerintegration/` |
| Strategy | Select configurable fee calculation rules | `features/feeconfig/` |
| Chain of Responsibility | Run fraud/limit checks in order and stop on rejection | `features/fraudchecks/domain/` |
| Observer / event-driven | Deliver outcomes to notifications and reconciliation | `features/notifications/`, `features/reconciliation/`, `shared/messaging/` |

The catalogue also covers Command for bounded retries of `Unknown` payments. The five patterns above satisfy the required count.

## 7. ElectroCo API v2 change request

Because the assignment did not provide a complete production wire specification, the implementation defines a local mock v2 contract: `payment_reference`, `account_id`, integer `amount_piasters`, and `request_signature` (HMAC-SHA256 over the documented fields). This is not an externally verified ElectroCo API.

Exactly these five files changed for the request:

1. `backend/src/main/java/com/paylink/backend/features/billerintegration/infrastructure/adapter/ElectroCoAdapter.java`
2. `backend/src/main/java/com/paylink/backend/features/billerintegration/infrastructure/adapter/ElectroCoV2Request.java`
3. `backend/src/main/java/com/paylink/backend/features/billerintegration/infrastructure/adapter/ElectroCoV2RequestFactory.java`
4. `backend/src/main/resources/application.properties`
5. `backend/src/test/java/com/paylink/backend/features/billerintegration/infrastructure/adapter/ElectroCoV2RequestFactoryTests.java`

See the [ElectroCo v2 change report](change-requests/electroco-v2.md) for the full contract. Payment processing, wallet, fees, fraud checks, and reconciliation were not modified for it.

## 8. CI, deployment, and rollback

The [GitHub Actions workflow](../.github/workflows/ci.yml) runs backend Maven verification against PostgreSQL, creates/uploads JaCoCo output, lints/builds the frontend, and builds backend/frontend Docker images. On pushes to `main`, it starts the full Compose application and checks the backend health endpoint and frontend response.

The `main` deployment runs on a temporary GitHub-hosted runner and is torn down after the health check. It verifies that the stack starts but does **not** leave a persistent team deployment. A maintained team host or self-hosted runner and a deployment job targeting it are still needed for that requirement.

For a persistent Compose host, record the known-good commit and back up PostgreSQL before a release. If health checks fail, return to that commit, rebuild/restart Compose, and check `/actuator/health`. Review Flyway migration compatibility before rolling application code back; schema changes may require restoring the pre-deployment database backup. The [Deployment Comparison](deployment-comparison.md) contains the rollback commands.

## 9. AI use and lessons

The [prompt log](prompt-log.md) contains **11 interactions**: **1 accepted without changes and 10 fixed or rejected** after review. Six entries dated December 15-18 each record an AI suggestion that was corrected or rejected. Examples include Spring dependencies suggested for domain code, event publishing before transaction commit, blocking `Thread.sleep` retries, a database constraint incompatible with terminal notification states, and fraud checks outside the relevant lock.

AI helped draft diagrams, test scaffolding, adapter boilerplate, and migration drafts. Review, compilation, tests, and domain invariants caught errors the suggestions missed. The lesson is to state constraints explicitly, check generated work against the domain model, and treat AI output as a draft rather than proof of correctness.

## 10. Demo and supporting documents

The [demo flow](../PAYLINK_DEMO_VIDEO_FLOW.md) covers a successful bill payment, failed payment and refund, and pipeline health check. The README provides local startup instructions and seeded demo-account guidance. Supporting evidence includes the [ADRs](adr/), [quality analysis](design/quality-analysis.md), [pattern catalogue](design/design-patterns.md), [requirements audit](requirements-implementation-audit.md), [prompt log](prompt-log.md), and [deployment comparison](deployment-comparison.md).
