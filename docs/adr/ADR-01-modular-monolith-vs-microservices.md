# ADR-01: Modular Monolith vs. Microservices Architecture

* **Status:** Accepted (Phase 1 baseline, retained through Phase 2)
* **Date:** 2026-11-24 (reviewed 2026-12-17)
* **Deciders:** PayLink Architecture & Backend Team

## Context

PayLink processes financial transactions (bill inquiries, wallet holds, biller integrations, fees/commissions, fraud checks, notifications, and reconciliation) with strict correctness guarantees: zero double charges, zero negative wallet balances, atomic idempotency, and full auditability.

## Decision

We adopt a **Layered Modular Monolith** structured into 13 strictly bounded feature packages under `com.paylink.backend.features.*` (`customer`, `wallet`, `billercatalog`, `billinquiry`, `paymentprocessing`, `agentcommission`, `fraudchecks`, `feeconfig`, `billerintegration`, `refund`, `notifications`, `reconciliation`, `audit`), enforcing Clean Architecture dependency direction so domain cores remain framework-free POJOs/records.

## Options Considered

| Option | Pros | Cons |
|---|---|---|
| **1. Layered Modular Monolith (Chosen)** | Single ACID database transaction across payment state, wallet ledger hold/capture, commission credit, and audit log; zero inter-service network latency on the critical payment path; simple Docker Compose deployment and debugging; strict package interfaces keep future extraction straightforward. | Shared JVM and PostgreSQL instance means noisy background consumers must be isolated (addressed via ADR-02). |
| **2. Fine-Grained Microservices from Day 1** | Independent scaling and deployment per module; isolated runtime failure domains. | Requires Saga/2PC coordination for hold + payment + commission + audit; adds network hops, distributed tracing, and operational complexity disproportionate to a 4-student project timeline; weakens strict ledger atomicity. |
| **3. Unstructured Layered Monolith (MVC without feature boundaries)** | Fastest initial scaffolding. | Leads to "big ball of mud" cross-table queries, breaks modifiability when adding billers or evolving Notifications/Reconciliation. |

## Consequences

* **Positive:** Concurrent payments on the same wallet are serialized inside a single PostgreSQL transaction using `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) and advisory locks, eliminating distributed double-spend races.
* **Positive:** Adding a new biller or changing ElectroCo to v2 requires editing only `features/billerintegration` and configuration.
* **Trade-off:** Background/high-latency side effects (Notifications and Reconciliation) must not block HTTP payment threads, which motivates **ADR-02** to decouple them via RabbitMQ in Phase 2.
