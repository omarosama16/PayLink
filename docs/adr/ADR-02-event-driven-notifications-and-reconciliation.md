# ADR-02: In-Memory Spring Events vs. RabbitMQ Broker for Notifications & Reconciliation

* **Status:** Accepted and Implemented (Phase 2 evolution)
* **Date:** 2026-12-16
* **Deciders:** PayLink Architecture & DevOps Team

## Context

In Phase 1, `PaymentService` published `PaymentOutcomeEvent` through Spring's in-process `ApplicationEventPublisher`, handled synchronously/async inside the same application context. However, the brief requires:
1. A biller or SMS provider outage must not block or fail payment completion (Hard Case #5, Resilience NFR).
2. Phase 2 must evolve at least **Notifications** and **Reconciliation** to an event-driven / broker-backed style running in `docker-compose.yml`.

## Decision

We retain a **dual-profile event bridge** in `shared/messaging/`:
* When running with the `rabbitmq` Spring profile (active in `docker-compose.yml`), `RabbitPaymentOutcomeBridge` listens `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` and publishes `PaymentOutcomeMessage` JSON payloads to the durable topic exchange `paylink.events` (`routingKey = payment.outcome`).
* Two independent durable queues consume from `paylink.events`:
  * `paylink.notifications` -> `RabbitNotificationEventListener` -> `NotificationService` (SMS & Push with 3x backoff retries).
  * `paylink.reconciliation` -> `RabbitReconciliationEventListener` -> `ReconciliationOutcomeRecorder` (materializes `reconciliation_payment_outcomes` read projection).
* When the `rabbitmq` profile is inactive (unit/fast integration tests), `NotificationEventListener` (`@Profile("!rabbitmq")`) handles `PaymentOutcomeEvent` in-process after commit.

## Options Considered

| Option | Pros | Cons |
|---|---|---|
| **1. RabbitMQ Topic Exchange + Profile-Gated In-Process Fallback (Chosen)** | Zero external broker dependency for fast JUnit integration tests while running full RabbitMQ fan-out in Docker Compose; durable queues survive consumer restarts; cleanly decouples Notifications & Reconciliation from payment latency. | Relies on `AFTER_COMMIT` publish (small window between DB commit and broker publish if the JVM crashes immediately). |
| **2. Pure In-Memory `ApplicationEventPublisher` Only** | Zero extra infrastructure. | Events in memory are lost on crash/restart; does not satisfy Phase 2 broker evolution or multi-consumer fan-out. |
| **3. Apache Kafka + Transactional Outbox Polling** | Log replay and guaranteed at-least-once delivery via DB outbox table. | Heavy ZooKeeper/KRaft footprint in local Docker Compose and excessive boilerplate for 2 consumer queues. |

## Consequences

* **Positive:** SMS gateway downtime or reconciliation consumer lag never delays or rolls back a customer payment.
* **Positive:** Adding another downstream consumer (e.g., analytics or loyalty) only requires binding a new queue to `paylink.events`.
* **Trade-off:** Requires `spring-boot-starter-rabbitmq` and the `rabbitmq:4-management` container in `docker-compose.yml`.
