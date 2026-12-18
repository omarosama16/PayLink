# PayLink Design Patterns Catalogue & AI Refactoring Critique

This document fulfills **Section 4, Phase 2 Item 3** of the PayLink Student Brief: for each pattern applied in the codebase, we record the domain problem, the naive code before refactoring, the AI refactoring prompt & answer summary, our engineering critique of the AI's answer, the final implemented design, and a repository folder mapping table.

---

## Pattern Mapping Table

| # | Pattern | Domain Problem Solved | Repository Folder(s) & Key Classes |
|---|---|---|---|
| 1 | **State** | Enforce the exact 8-state, 9-transition payment lifecycle and block illegal transitions (e.g. `Unknown -> Refunded`) | `backend/src/main/java/com/paylink/backend/features/paymentprocessing/domain/` (`Payment`, `PaymentState`, `PaymentStateHandler`, `PaymentStateHandlers`) |
| 2 | **Adapter + Factory** | Hide heterogeneous biller protocols (REST JSON v2, SOAP XML, Async Callback, Batch CSV) so adding/changing a biller leaves core payment logic untouched | `backend/src/main/java/com/paylink/backend/features/billerintegration/` (`BillerAdapter`, `BillerAdapterFactory`, `DefaultBillerAdapterFactory`, `ElectroCoAdapter`, `AquaCoAdapter`, `TopUpNetAdapter`, `NetCoAdapter`) |
| 3 | **Strategy** | Calculate fixed, percentage, tiered, and promotional fees dynamically from DB rules without conditional branching in payment orchestration | `backend/src/main/java/com/paylink/backend/features/feeconfig/` (`FeeStrategy`, `FixedFeeStrategy`, `PercentageFeeStrategy`, `TieredFeeStrategy`, `PromotionFeeStrategy`, `FeeCalculator`) |
| 4 | **Chain of Responsibility** | Evaluate ordered fraud & limit rules (blocked account -> single payment -> daily limit -> velocity block) with fail-fast short-circuiting | `backend/src/main/java/com/paylink/backend/features/fraudchecks/domain/` (`FraudCheckHandler`, `BlockedAccountCheck`, `SinglePaymentLimitCheck`, `DailyLimitCheck`, `VelocityCheck`) |
| 5 | **Observer (Event-Driven)** | Decouple SMS/Push notifications and reconciliation projections from payment transaction commits | `backend/src/main/java/com/paylink/backend/features/notifications/`, `reconciliation/`, `shared/messaging/` (`PaymentOutcomeEvent`, `NotificationEventListener`, `RabbitPaymentOutcomeBridge`, `RabbitNotificationEventListener`, `RabbitReconciliationEventListener`) |
| 6 | **Command** | Encapsulate `Unknown` payment status re-query operations with `1m / 5m / 15m` (max 3 attempts) retry schedules | `backend/src/main/java/com/paylink/backend/features/paymentprocessing/` (`RetryCommand`, `RetryPolicy`, `PaymentApplicationService`) |

---

## 1. State Pattern — Payment Life Cycle (`PaymentStateHandler` / `PaymentStateHandlers`)

* **Problem:** A `Payment` has 8 states (`Initiated`, `FundsHeld`, `SentToBiller`, `Completed`, `Failed`, `Unknown`, `Rejected`, `Refunded`) and only 9 legal transitions. Crucially, `Unknown` must never transition directly to `Refunded`, and terminal states must reject invalid mutations while absorbing duplicate callbacks idempotently.
* **Code Before:** `Payment.java` used ad-hoc `if (currentState != ...)` checks scattered across methods (`confirm()`, `fail()`, `markUnknown()`, `reject()`, `refund()`), while `PaymentStateHandler` existed as an unimplemented interface.
* **AI Prompt & Answer:** We prompted the AI to implement `PaymentStateHandler` with state-specific handler classes for all 8 states. The AI initially suggested making each handler a Spring `@Component` bean injected into `Payment`, and threw an exception on duplicate `Completed` callbacks.
* **Critique of AI Answer:**
  1. **Clean Architecture violation:** Injecting Spring `@Component` beans into the `Payment` domain entity would couple pure domain logic to the Spring container.
  2. **Hard Case #6 regression:** Throwing on repeated `confirm()` in `Completed` state breaks idempotent duplicate callback handling (TopUpNet sending `"success"` twice).
  3. **Fixed in Final Code:** Implemented `PaymentStateHandlers` as a pure Java `EnumMap<PaymentState, PaymentStateHandler>` registry with package-private `BaseStateHandler` + 8 concrete state handlers (`InitiatedStateHandler`, ..., `RefundedStateHandler`), returning `null` (idempotent no-op) for duplicate terminal/unknown transitions and throwing `IllegalStateException` for illegal ones.

---

## 2. Adapter + Factory Pattern — Biller Protocols (`BillerAdapter`, `BillerAdapterFactory`)

* **Problem:** ElectroCo (REST JSON v2 with piastres & HMAC signing), AquaCo (SOAP XML with overpayment rejection), TopUpNet (async accepted + callback), and NetCo (batch CSV, no live inquiry) expose incompatible protocols. Core payment orchestration must remain invariant when adding billers or migrating ElectroCo to v2.
* **Code Before:** Procedural `switch (biller.getCode())` branching inside `PaymentService` directly formatting payloads and parsing responses.
* **AI Prompt & Answer:** Asked the AI to refactor biller calls behind `BillerAdapter` and `BillerAdapterFactory`. The AI produced a `switch` statement inside `DefaultBillerAdapterFactory` constructor mapping hardcoded enum constants to `new ElectroCoAdapter()`, `new AquaCoAdapter()`.
* **Critique of AI Answer:**
  1. **Violates Open-Closed Principle / Hard Case #8:** Hardcoding a `switch` in `DefaultBillerAdapterFactory` forces editing the factory every time a new biller adapter class is added.
  2. **Breaks Spring DI:** Constructing adapters with `new` prevented injecting `ElectroCoV2RequestFactory` or `PaymentOrchestrator` into `TopUpNetAdapter`.
  3. **Fixed in Final Code:** `DefaultBillerAdapterFactory` accepts `List<BillerAdapter>` injected by Spring and dynamically matches `<CODE>Adapter` by class simple name (verified in `DefaultBillerAdapterFactoryTests`).

---

## 3. Strategy Pattern — Fee Calculation (`FeeStrategy` & `FeeCalculator`)

* **Problem:** Utility fees vary by category and runtime configuration: fixed 2.50 EGP (electricity/water), 1.5% min 1.00 EGP (mobile), tiered 2.00/4.00 EGP (internet), and 0.00 EGP during configurable biller promotions.
* **Code Before:** Nested `if/else` over `ServiceCategory` and promotion dates inside `PaymentService` / `BillInquiryService`.
* **AI Prompt & Answer:** Requested a `FeeStrategy` hierarchy using `BigDecimal`. The AI initially used `double` for percentage math (`amount * 0.015`) and checked promotions inside each strategy class.
* **Critique of AI Answer:**
  1. **Floating-point precision bug:** Using `double` violates Brief Section 2.6 ("All money uses exact decimal types, never floating point").
  2. **Duplicated promo logic:** Duplicating promotion date checks inside `FixedFeeStrategy`, `PercentageFeeStrategy`, and `TieredFeeStrategy` violates DRY.
  3. **Fixed in Final Code:** All strategies (`FixedFeeStrategy`, `PercentageFeeStrategy`, `TieredFeeStrategy`, `PromotionFeeStrategy`) use `BigDecimal` with `RoundingMode.HALF_UP` (scale 2), and `FeeCalculator.selectStrategy(...)` resolves active promotions first before selecting the configured DB `FeeRule`.

---

## 4. Chain of Responsibility — Fraud & Limit Checks (`FraudCheckHandler`)

* **Problem:** Before holding wallet funds, every payment must pass an ordered pipeline of risk checks: blocked account -> single payment min/max -> daily limit (5,000 basic / 30,000 verified) -> velocity limit (>5 attempts in 60s triggers a 10-minute block).
* **Code Before:** Sequential `if` statements in `PaymentApplicationService` that mixed validation, DB queries, and rejection state updates.
* **AI Prompt & Answer:** Asked the AI to design a `FraudCheckHandler` chain. The AI generated a linked list `setNext(handler)` without cycle detection and placed `VelocityCheck` before `BlockedAccountCheck`.
* **Critique of AI Answer:**
  1. **Ordering & Cycle risk:** Running `VelocityCheck` before `BlockedAccountCheck` meant already-blocked accounts incremented/re-evaluated velocity unnecessarily; missing cycle detection in `setNext` allowed infinite loops if miswired.
  2. **Concurrency risk:** Computing `spentToday` and `recentAttempts` outside the customer lock allowed concurrent requests to bypass daily/velocity limits.
  3. **Fixed in Final Code:** `FraudCheckHandler.setNext` enforces a cycle check (`FraudChecksDomainTests` tests it), `PaymentApplicationService` orders `BlockedAccountCheck -> SinglePaymentLimitCheck -> DailyLimitCheck -> VelocityCheck`, and `PaymentService.preparePayment` builds/executes the chain inside a per-customer `pg_advisory_xact_lock`.

---

## 5. Observer Pattern — Event-Driven Notifications & Reconciliation (`PaymentOutcomeEvent`, RabbitMQ Bridge)

* **Problem:** Hard Case #5 requires that an SMS gateway outage never fails or blocks a completed payment, and Phase 2 requires evolving Notifications and Reconciliation to an event-driven architecture.
* **Code Before:** `PaymentService` injected `NotificationService` directly and called `notifyPaymentCompleted(...)` inside the payment transaction.
* **AI Prompt & Answer:** Prompted the AI to decouple via Spring events and RabbitMQ. The AI published the event directly inside `@Transactional` without `AFTER_COMMIT` and used `spring-boot-starter-amqp` in `pom.xml`.
* **Critique of AI Answer:**
  1. **Premature event dispatch:** Publishing before transaction commit lets consumers query the DB before the `Completed`/`Refunded` state is visible, or send an SMS for a transaction that later rolls back.
  2. **Spring Boot 4.2.0 dependency bug:** In Spring Boot 4.2.0, `spring-boot-starter-amqp` only includes generic AMQP 1.0, omitting `RabbitTemplate`/`@RabbitListener`.
  3. **Fixed in Final Code:** Switched `pom.xml` to `spring-boot-starter-rabbitmq`, used `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` on both `NotificationEventListener` (`!rabbitmq`) and `RabbitPaymentOutcomeBridge` (`rabbitmq`), fanning out to independent `paylink.notifications` and `paylink.reconciliation` queues.

---

## 6. Command Pattern — Bounded `Unknown` Payment Retries (`RetryCommand`, `RetryPolicy`)

* **Problem:** Timed-out (`Unknown`) payments must be re-queried at most 3 times (after 1, 5, and 15 minutes) before waiting for nightly settlement reconciliation.
* **Code Before:** `PaymentApplicationService.retryUnknownPayments()` polled the oldest 100 `Unknown` payments every 60 seconds indefinitely without tracking `retry_count` or backoff timestamps.
* **AI Prompt & Answer:** Prompted the AI to connect `RetryCommand` and `RetryPolicy` to scheduled re-queries. The AI suggested `Thread.sleep(delay.toMillis())` inside `RetryCommand.execute()`.
* **Critique of AI Answer:**
  1. **Thread starvation:** Sleeping for 1, 5, or 15 minutes on a `@Scheduled` worker thread blocks all other pending payments.
  2. **Fixed in Final Code:** Persisted `next_retry_at` and `retry_count` (`V9__phase2_logic_fixes.sql`), scheduled `next_retry_at` via `RetryPolicy` (`1m`, `5m`, `15m`, max 3), and had `PaymentApplicationService.retryUnknownPayments()` select only due rows (`next_retry_at <= now AND retry_count < maxAttempts`) wrapped in `RetryCommand`.
