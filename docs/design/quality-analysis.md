# PayLink Architecture Quality Analysis

* **Scope:** One-page evaluation of **Performance**, **Availability**, and **Modifiability** for PayLink's Modular Monolith + RabbitMQ Event-Driven architecture (`ADR-01`–`ADR-03`).

---

## 1. Performance

* **Target (Brief Section 3.3):** Sustain **100 payments/second** for 1 minute against mock billers without balance corruption or timeout cascade.
* **How the design supports it:**
  * **Short-lived database locks:** `PaymentService` separates idempotency initiation, fraud/hold preparation (`PESSIMISTIC_WRITE` on the single customer `wallets` row + `pg_advisory_xact_lock` per customer/idempotency key), and external biller HTTP/adapter calls. **No database transaction or wallet lock is held while waiting on external billers** (e.g., AquaCo 2–4s or a 10s timeout).
  * **Asynchronous offloading:** Notification delivery (SMS/Push) and reconciliation projection writes are offloaded via RabbitMQ (`paylink.events`) after transaction commit, keeping the synchronous payment response path minimal.
  * **Indexed queries:** Flyway migrations index `payments(customer_id)`, `payments(current_state)`, `ledger_entries(wallet_id)`, and `notifications(status, next_attempt_at)`.
* **Observed bottleneck & mitigation:** Per-wallet ledger summation (`O(entries_per_wallet)`) is negligible for typical consumer volumes (<1,000 entries), though high-volume agent wallets would need periodic balance checkpoints at larger scale.

## 2. Availability & Resilience

* **Target (Brief Section 3.3):** A biller or SMS outage must not stop payments to other billers or fail completed payments.
* **How the design supports it:**
  * **10-second biller timeout isolation:** `PaymentService.invokeWithTimeout` enforces `paylink.payments.biller-timeout=PT10S` on every biller call. Slow/hung billers transition the payment to `Unknown` (keeping funds safely held) rather than exhausting web worker threads indefinitely.
  * **Bounded retries & reconciliation fallback:** `Unknown` payments are re-queried up to 3 times (`1m`, `5m`, `15m` via `RetryPolicy` and `RetryCommand`) and resolved definitively by nightly settlement reconciliation (`DatabaseReconciliationService`).
  * **Notification & broker durability:** Failed SMS/Push deliveries retry 3 times (`1m`, `5m`, `15m`) before marking `UNDELIVERED` without rolling back completed payments. Durable RabbitMQ queues buffer events during temporary listener restarts, and Docker Compose healthchecks (`postgres`, `rabbitmq`, `backend`) prevent traffic before dependencies are ready.
* **Single points of failure (local deployment):** Single PostgreSQL and backend container instances in `docker-compose.yml`; cloud deployment options in `docs/deployment-comparison.md` address HA replicas.

## 3. Modifiability

* **Target (Brief Section 3.3 & 2.4):** Adding a biller or absorbing ElectroCo v2 touches **only** `billerintegration` and configuration.
* **How the design supports it:**
  * **Dependency Inversion + Adapter + Factory:** `PaymentApplicationService` and `PaymentService` depend solely on `BillerAdapter` and `BillerAdapterFactory`. Concrete protocols (ElectroCo REST JSON v2 with HMAC-SHA256 & piastres, AquaCo SOAP/XML, TopUpNet async callbacks, NetCo batch CSV) live behind `features/billerintegration/infrastructure/adapter/`.
  * **Evidence (ElectroCo v2 Change Request):** Migrating ElectroCo to `payment_reference`, `account_id`, `amount_piasters`, and HMAC-SHA256 `request_signature` required changes **only** inside `ElectroCoAdapter`, `ElectroCoV2Request`, `ElectroCoV2RequestFactory`, `application.properties`, and unit tests (`docs/change-requests/electroco-v2.md`). Zero lines changed in `paymentprocessing`, `wallet`, `feeconfig`, `fraudchecks`, or `reconciliation`.
  * **Runtime rule modifiability (FR-24):** Fees, limits, velocity thresholds, and promotions are stored in `fee_and_limit_config` and `fee_rules`, editable via `PUT /api/admin/fee-configuration` without redeploying.
