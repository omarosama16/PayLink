# PayLink — Phase 2 Final Project Report

* **System:** PayLink Bill-Payment & Digital Wallet Backend + Operations Dashboard
* **Tech Stack:** Java 21, Spring Boot 4.2.0, PostgreSQL 17, Flyway (`V1`–`V9`, 18 tables), RabbitMQ 4, Next.js 16 (React 19), Docker Compose, GitHub Actions
* **API Footprint:** 30+ REST endpoints documented via Springdoc OpenAPI (`/swagger-ui.html`) + `/actuator/health`

---

## 1. Architecture Overview & Phase 2 Evolution

PayLink is built as a **Layered Modular Monolith** with 13 bounded feature modules under `com.paylink.backend.features.*` (`customer`, `wallet`, `billercatalog`, `billinquiry`, `paymentprocessing`, `agentcommission`, `fraudchecks`, `feeconfig`, `billerintegration`, `refund`, `notifications`, `reconciliation`, `audit`), enforcing Clean Architecture inward dependency rules.

* **Core Correctness Invariants:**
  * **Append-only Ledger:** `wallets` stores no mutable balance columns (`V1`). Available and held balances are computed from `ledger_entries` (`TOP_UP`, `HOLD`, `RELEASE_HOLD`, `DEBIT`, `FEE_INCOME`, `COMMISSION`, `REFUND`) under `PESSIMISTIC_WRITE` row locks (`SELECT ... FOR UPDATE`).
  * **Strict Payment Life Cycle:** 8 states and 9 allowed transitions enforced by `PaymentStateHandlers` (State pattern). `Unknown` payments keep funds held and never auto-refund until confirmed failed or absent from reconciliation.
  * **Concurrency & Idempotency:** PostgreSQL advisory locks (`pg_advisory_xact_lock`) serialize idempotency keys and per-customer limit/velocity/hold evaluation (`PaymentService.preparePayment`).
* **Event-Driven Evolution (Phase 2):**
  * Notifications and Reconciliation evolved to asynchronous RabbitMQ consumers (`paylink.events` topic exchange -> `paylink.notifications` & `paylink.reconciliation` durable queues) running in `docker-compose.yml`.
  * **ADRs & Quality Analysis:** See [`docs/adr/`](adr/) (`ADR-01`, `ADR-02`, `ADR-03`) and [`docs/design/quality-analysis.md`](design/quality-analysis.md).

---

## 2. Design Pattern Catalogue

Six patterns are applied for concrete engineering reasons, documented with before/after code and AI critiques in [`docs/design/design-patterns.md`](design/design-patterns.md):
1. **State (`PaymentStateHandler` / `PaymentStateHandlers`)** — 8-state payment lifecycle guard & idempotent terminal callbacks.
2. **Adapter + Factory (`BillerAdapter`, `DefaultBillerAdapterFactory`)** — Isolates ElectroCo REST JSON v2, AquaCo SOAP XML, TopUpNet async callbacks, and NetCo batch CSV.
3. **Strategy (`FeeStrategy` hierarchy + `FeeCalculator`)** — Fixed, percentage, tiered, and promotional fees via `BigDecimal`.
4. **Chain of Responsibility (`FraudCheckHandler`)** — Ordered fail-fast checks (`BlockedAccount -> SingleLimit -> DailyLimit -> Velocity`).
5. **Observer (`PaymentOutcomeEvent` + RabbitMQ Bridge)** — Decouples SMS/Push notifications and reconciliation projections from payment commit.
6. **Command (`RetryCommand` + `RetryPolicy`)** — Encapsulates bounded `Unknown` status re-queries (`1m`, `5m`, `15m`, max 3 attempts).

---

## 3. ElectroCo v2 Change Request Absorption

ElectroCo's v2 API contract (renamed fields `payment_reference`/`account_id`, amounts in integer `amount_piasters`, and HMAC-SHA256 `request_signature`) was absorbed strictly inside the `billerintegration` module and configuration without modifying `paymentprocessing`, `wallet`, `feeconfig`, or `reconciliation`.
* Exact changed files and contract details: [`docs/change-requests/electroco-v2.md`](change-requests/electroco-v2.md).

---

## 4. Test Suite, Hard Cases & Domain Coverage

* **Domain Unit Coverage (JaCoCo):** **93.6% line coverage (439 / 469 lines)** across `com.paylink.backend.features.*.domain.*`, exceeding the 70% CI gate (`backend/pom.xml`).
* **8 Hard Cases (`PaymentHardCaseIntegrationTests` & Unit Tests):**
  1. Duplicate payment idempotency key -> single charge, original payment returned.
  2. ElectroCo >10s timeout (`10.5s` delay vs `PT10S` timeout) -> `Unknown`, funds stay held, retry scheduled.
  3. AquaCo refusal -> `Failed -> Refunded`, hold released, failure SMS queued with reason.
  4. Concurrent payments exceeding balance -> one `Completed`, one `Rejected`, zero negative balance.
  5. SMS provider down -> payment stays `Completed`; notification retries 3x then marks `UNDELIVERED`.
  6. Duplicate TopUpNet `"Completed"` callback -> ignored once, `DUPLICATE_BILLER_CALLBACK_IGNORED` audited.
  7. Settlement file listing a `Failed` payment as `PAID` -> discrepancy flagged in report.
  8. Adding a new biller -> `DefaultBillerAdapterFactoryTests` verifies zero changes to other modules.

---

## 5. CI/CD Pipeline, Deployment & Comparison

* **Pipeline (`.github/workflows/ci.yml`):** On every push/PR, runs PostgreSQL-backed `./mvnw -B clean verify` (with JaCoCo >=70% domain gate), Next.js `npm run lint` & `npm run build`, and Docker image builds. On push to `main`, runs `deploy-and-healthcheck` via `docker compose up -d --build` and probes `/actuator/health` and `:3000`.
* **Cloud Deployment Comparison & Rollback:** See [`docs/deployment-comparison.md`](deployment-comparison.md).

---

## 6. Lessons About AI (From Prompt Log)

Across **11 logged AI interactions** (`docs/prompt-log.md` — 5 in Phase 1, 6 in Phase 2):
* **Accepted on first attempt:** **1 / 11** (Entry 5, after applying strict upfront invariants learned from Entries 1–4).
* **Fixed or rejected due to defects:** **10 / 11** (4 in Phase 1 UML design, 6 in Phase 2 code/infra).
* **Key takeaways:** AI accelerated boilerplate (DTOs, Flyway skeletons, test scaffolding) but repeatedly missed subtle system invariants unless constrained and verified by tests/compilers—specifically: (a) Spring Boot 4.2.0 splitting `spring-boot-starter-rabbitmq` from `spring-boot-starter-amqp`, (b) `V6` `next_attempt_at NOT NULL` conflicting with `markSent(null)`/`markUndelivered(null)`, (c) `Thread.sleep` inside `@Scheduled` retry commands, and (d) fraud checks running outside database locks.
