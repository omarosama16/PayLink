# Requirements implementation audit

Status is based on the current source, API, migrations, and automated tests. “Implemented” means the code path exists; the evidence column points to the main implementation or test. NFR-3 is deliberately marked unmeasured until the load workload is run on an isolated database.

## Functional requirements

| ID | Status | Implementation and evidence |
| --- | --- | --- |
| FR-1 | Implemented | Customer registration and wallet provisioning: `features/customer` and `features/wallet`; integration test registers customers. |
| FR-2 | Implemented | Admin-only verification upgrade and runtime daily limit selection: `CustomerController`, `DefaultCustomerService`, `DailyLimitCheck`. |
| FR-3 | Implemented | Available/held balances and descending ledger history: `WalletController`, `WalletLedgerService`, `LedgerTable`. |
| FR-4 | Implemented | Simulated card top-up for the owner and cash top-up by an active Agent for another customer: `WalletController`, `OwnershipAuthorization`; role integration tests. |
| FR-5 | Implemented | Append-only `ledger_entries`; wallet balances are derived from entries; wallet movements create audit rows: `Wallet`, `WalletLedgerService`. |
| FR-6 | Implemented | Admin biller/service create, edit, and disable operations: `BillerCatalogController`, catalog application services. |
| FR-7 | Implemented | Active billers and their service fields are exposed by the catalog API and UI: `BillerCatalogController`, `CatalogPage`. |
| FR-8 | Implemented | Inquiry returns bill amount, fee, and total: `BillInquiryController`, `DefaultBillInquiryService`; inquiry latency integration test. |
| FR-9 | Implemented | Payment orchestration validates, holds, calls the adapter, and completes or rejects: `PaymentController`, `PaymentService`. |
| FR-10 | Implemented | Duplicate idempotency key returns the original payment; integration test verifies one charge. |
| FR-11 | Implemented | State handlers reject illegal lifecycle transitions: `PaymentStateHandlers`, `PaymentStateHandler`, `PaymentTests`. |
| FR-12 | Implemented | Holds precede adapter calls; definitive failure releases the hold and records transitions: `PaymentService`; failure integration test. |
| FR-13 | Implemented | Timeouts become `Unknown`; retry policy and scheduled reconciliation preserve held funds: `PaymentService`, `RetryPolicy`, `PaymentApplicationService`; integration test. |
| FR-14 | Implemented | TopUpNet callback secret validation, idempotent completion, and duplicate audit: `TopUpNetCallbackController`, `TopUpNetAdapter`; integration test. |
| FR-15 | Implemented | ElectroCo REST/JSON, AquaCo SOAP/XML, TopUpNet async, and NetCo batch adapters: `features/billerintegration/infrastructure/adapter`. |
| FR-16 | Implemented | Fixed, percentage, tiered, and time-window promotion strategies: `features/feeconfig/domain`; fee tests. |
| FR-17 | Implemented | Agent terminal payments credit the configured commission only on completion: `CommissionCalculator`, payment integration tests. |
| FR-18 | Implemented and regression-tested | Single-payment and daily limits return clear rejection reasons. A regression test now verifies a 4,900 EGP payment is not counted twice, then rejects a later amount that exceeds the BASIC daily limit. |
| FR-19 | Implemented | Velocity check rejects the sixth attempt in the configured window and applies a timed block: `VelocityCheck`, `FraudChecksDomainTests`. |
| FR-20 | Implemented | Payment lookup returns the payment and newest-first transition history: `PaymentController`, `PaymentService`, support UI. |
| FR-21 | Implemented | Support/admin block and unblock with required reason and audit: `CustomerController`, `DefaultCustomerService`; security tests. |
| FR-22 | Implemented | Completion/failure events create SMS and push notifications: `NotificationEventListener`, notification providers. |
| FR-23 | Implemented | Failed delivery retries three times and becomes undelivered without changing payment state: `NotificationServiceTests`, payment integration test. |
| FR-24 | Implemented | Admin runtime fee/limit update, persisted in PostgreSQL and read by subsequent payment checks: `FeeConfigurationController`, `DatabaseFeeConfigurationService`. |
| FR-25 | Implemented | Ledger movements and admin/support actions write actor, time, and reason to `audit_logs`: `WalletLedgerService`, `JpaAuditRecorder`, action services. |
| FR-26 | Implemented | Settlement JSON/CSV upload, reconciliation, and discrepancy reporting: `ReconciliationController`, `DatabaseReconciliationService`; integration test. |
| FR-27 | Implemented | Customer refund request, support approval/rejection, ledger refund, and commission reversal: `RefundController`, `RefundService`; integration tests. |
| FR-28 | Implemented | Admin daily totals include payments, fee income, commissions, and failures by biller: `PaymentReportController`, `PaymentReportService`, admin dashboard. |

## Non-functional requirements

| ID | Status | Evidence / measurement |
| --- | --- | --- |
| NFR-1 | Implemented and tested | Duplicate idempotency and simultaneous-wallet-spend integration tests assert one charge and one successful payment. |
| NFR-2 | Implemented and tested | Wallet ledger derives nonnegative available funds; concurrency integration test asserts zero available/held remainder and no double spend. |
| NFR-3 | Workload implemented; target unmeasured | Run [`backend/load-test/README.md`](../backend/load-test/README.md) on an isolated PostgreSQL database. It schedules 100 payments/second for 60 seconds; no benchmark result is claimed until run. |
| NFR-4 | Implemented and tested | Adapter isolation test forces ElectroCo failure and verifies AquaCo remains callable. |
| NFR-5 | Implemented and tested | Adapter discovery test verifies a new adapter is registered by its own class; ElectroCo v2 change request documents isolated module changes. |
| NFR-6 | Implemented and tested | Wallet movement persistence records an audit row for every ledger entry; integration test checks type, reason, and timestamp. |
| NFR-7 | Passed | `mvn clean verify` passed the JaCoCo 70% feature-domain gate. The combined feature-domain and biller-adapter report measured 93.03% line coverage (601/646 lines). CI publishes the report. |
| NFR-8 | Implemented and tested | Integration test measures 20 warmed ElectroCo inquiries and asserts p95 under 2 seconds. |

## Technical requirements

| Requirement | Status | Evidence |
| --- | --- | --- |
| Declared stack | Done | Java 21, Spring Boot, PostgreSQL, Next.js, Docker Compose, and GitHub Actions. |
| Relational schema and migrations | Done | PostgreSQL schema has more than 10 tables; Flyway migrations `V1` through `V15`. |
| 20+ documented REST endpoints | Done | SpringDoc OpenAPI exposes the REST controllers and DTO schemas through `/v3/api-docs` and Swagger UI. |
| Asynchronous flow | Done | Application events and RabbitMQ bridges for notification/reconciliation outcomes. |
| Five real design patterns | Done | Adapter, Factory, Strategy, State, Chain of Responsibility, Observer, and Command are documented and used. |
| Modular monolith and architecture decisions | Done | Feature packages, application ports, and ADR-01 through ADR-03. |
| Docker and Compose | Done | Backend/frontend Dockerfiles plus Compose services for PostgreSQL, RabbitMQ, backend, and frontend. Mock billers run inside backend adapters. |
| CI/CD | Done | Workflow builds/tests/coverage, lints/builds frontend, builds images, and deploys/health-checks the ephemeral stack on `main`. |
| Unit, integration, API/database, and hard-case tests | Done | Domain tests, MockMvc/database integration tests, and automated coverage for the eight listed hard cases. |
| UI | Done | English multi-page Next.js dashboard with role-based pages. |
