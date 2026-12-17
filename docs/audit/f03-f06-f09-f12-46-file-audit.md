# PayLink F-03 / F-06 / F-09 / F-12 — 46-file implementation audit

**Baseline audited:** the 46-file implementation inventory (37 additions + 9 modifications) in `PayLink-implemented.zip`.
**Architecture baseline:** `docs/design/architecture.md` and `docs/design/module-boundaries.md`.
**Current working tree:** includes a follow-up dependency-boundary refactor. Eight original implementation files were removed because their responsibilities were moved behind feature-owned ports/adapters; 18 replacement/support source files were added and five files were further modified relative to the original implementation archive (plus this audit report).

## Executive result

The initial implementation was not fully architecture-compliant. The main violations were application/API code reaching directly into persistence implementations and the commission module writing directly to Wallet's `ledger_entries` table. These were refactored so that:

- Commission application logic now depends on Payment, Customer, Fee Configuration, and Wallet contracts.
- The Wallet-owned infrastructure adapter is the only new commission component that appends to `ledger_entries`.
- The callback controller is thin; callback coordination and receipt persistence are behind an application use case and receipt-store port.
- Settlement import persistence is in Reconciliation infrastructure; the controller and scheduler depend on an application use-case interface.
- Biller Catalog's JPA-backed implementation is in infrastructure, not the application package.
- A static package scan found no remaining `application -> infrastructure`, `api -> infrastructure`, or `domain -> Spring/JPA` imports in feature packages.

This is an architecture/static audit, **not a successful build or production certification**. Maven could not download the configured Maven distribution in this environment; Docker CLI was unavailable. YAML syntax for `application.yaml` and `docker-compose.yml` was parsed successfully.

## Audit of the original 46 files

Status meanings: **OK** = structure/role is consistent with the design; **FIXED** = an identified issue was corrected in the current tree; **LIMITED** = intentionally incomplete or requires external contract/test validation; **MOVED** = superseded by a feature-owned port/adapter after the audit.

### Original additions (37)

| # | Original file | Audit result |
|---:|---|---|
| 1 | `.env.example` | OK — local configuration template only; keep real secrets out of version control. |
| 2 | `backend/src/main/java/com/paylink/backend/features/agentcommission/application/CommissionAccountingService.java` | FIXED — now an application contract; no JPA or cross-feature persistence dependency. |
| 3 | `.../agentcommission/infrastructure/persistence/AgentActiveProjection.java` | MOVED — obsolete persistence projection removed; Customer-owned eligibility query now supplies the contract. |
| 4 | `.../agentcommission/infrastructure/persistence/AgentCommissionRepository.java` | MOVED — removed cross-feature native queries; Customer and Wallet now expose owner-side contracts/adapters. |
| 5 | `.../agentcommission/infrastructure/persistence/CommissionConfigProjection.java` | MOVED — Fee Configuration owns the commission-rate query. |
| 6 | `.../agentcommission/infrastructure/persistence/CommissionLedgerEntity.java` | MOVED — removed; Wallet owns the ledger entity mapping. |
| 7 | `.../agentcommission/infrastructure/persistence/CommissionLedgerJpaRepository.java` | MOVED — removed; Wallet owns the commission ledger repository. |
| 8 | `.../audit/infrastructure/persistence/AuditLogEntity.java` | LIMITED — mapping follows `audit_logs`; actor ID may be null with API-key-only admin authentication. |
| 9 | `.../audit/infrastructure/persistence/AuditLogJpaRepository.java` | OK — repository is in Audit infrastructure. |
| 10 | `.../audit/infrastructure/persistence/AuditRecorderAdapter.java` | OK — implements the Audit application contract; caller transaction is relied on for atomicity. |
| 11 | `.../billercatalog/api/BillerCatalogController.java` | OK — calls the catalog application contract; admin access is guarded by the shared API-key filter. |
| 12 | `.../billercatalog/application/BillerCatalogServiceImpl.java` | MOVED — JPA-backed implementation moved to `billercatalog/infrastructure/service/BillerCatalogServiceAdapter.java`. |
| 13 | `.../billercatalog/infrastructure/persistence/BillerEntity.java` | OK — infrastructure mapping for `billers`. |
| 14 | `.../billercatalog/infrastructure/persistence/BillerJpaRepository.java` | OK — catalog-owned persistence repository. |
| 15 | `.../billercatalog/infrastructure/persistence/ServiceEntity.java` | OK — maps JSONB required fields and amount bounds; domain conversion remains in adapter. |
| 16 | `.../billercatalog/infrastructure/persistence/ServiceJpaRepository.java` | FIXED — added biller-scoped lookup for disabling services without scanning all services. |
| 17 | `.../billerintegration/api/BillerCallbackController.java` | FIXED — now delegates to the callback application service; no persistence imports. |
| 18 | `.../billerintegration/application/BillerAdapterFactoryImpl.java` | LIMITED — code-based adapter selection works for current adapters; protocol fallback is only useful when an adapter is registered under that protocol key. |
| 19 | `.../billerintegration/infrastructure/adapter/NetCoAdapter.java` | LIMITED — explicitly deferred Phase 2 placeholder; not a production adapter. |
| 20 | `.../billerintegration/infrastructure/persistence/BillerCallbackReceiptEntity.java` | OK — unique receipt identity is enforced by the database constraint. |
| 21 | `.../billerintegration/infrastructure/persistence/BillerCallbackReceiptRepository.java` | OK — repository remains inside Biller Integration infrastructure. |
| 22 | `.../reconciliation/api/SettlementController.java` | FIXED — now depends on `SettlementImportUseCase`, not an infrastructure implementation. |
| 23 | `.../reconciliation/application/NightlySettlementJob.java` | MOVED — scheduling/filesystem code moved to `reconciliation/infrastructure/scheduling`. |
| 24 | `.../reconciliation/application/ReconciliationServiceImpl.java` | OK — domain-level matching logic; Unknown resolution is deliberately not performed here. |
| 25 | `.../reconciliation/application/SettlementImportService.java` | MOVED — JPA/CSV implementation moved to `reconciliation/infrastructure/importer/SettlementImportAdapter.java`. |
| 26 | `.../reconciliation/infrastructure/persistence/ReconciliationDiscrepancyEntity.java` | OK — maps discrepancy rows; only known-payment mismatches currently create discrepancy records. |
| 27 | `.../reconciliation/infrastructure/persistence/ReconciliationDiscrepancyJpaRepository.java` | OK — reconciliation-owned repository. |
| 28 | `.../reconciliation/infrastructure/persistence/ReconciliationReportEntity.java` | OK — report counters persisted separately from domain report. |
| 29 | `.../reconciliation/infrastructure/persistence/ReconciliationReportJpaRepository.java` | OK — reconciliation-owned repository. |
| 30 | `.../reconciliation/infrastructure/persistence/SettlementFileEntity.java` | OK — file metadata mapping. |
| 31 | `.../reconciliation/infrastructure/persistence/SettlementFileJpaRepository.java` | OK — reconciliation-owned repository. |
| 32 | `.../reconciliation/infrastructure/persistence/SettlementRecordEntity.java` | OK — settlement row mapping uses `BigDecimal` and enum persistence. |
| 33 | `.../reconciliation/infrastructure/persistence/SettlementRecordJpaRepository.java` | OK — reconciliation-owned repository. |
| 34 | `.../shared/api/AdminApiKeyFilter.java` | LIMITED — appropriate temporary deployment gate, not user/role authorization; cannot provide a real admin actor ID. |
| 35 | `backend/src/main/resources/db/migration/V2__feature_integrity.sql` | OK — adds callback uniqueness, commission idempotency and catalog constraints; validate against existing production data before applying. |
| 36 | `.../agentcommission/CommissionCalculatorTests.java` | LIMITED — covers percentage/rounding and zero fee only; not commission eligibility, wallet credit, or duplicate callback integration. |
| 37 | `.../reconciliation/ReconciliationServiceImplTests.java` | LIMITED — covers matching and discrepancy basics; not CSV persistence, duplicate files, scheduling, or Unknown resolution. |

### Original modified files (9)

| # | Original file | Audit result |
|---:|---|---|
| 38 | `backend/src/main/java/com/paylink/backend/BackendApplication.java` | OK — application bootstrap; scheduling configuration must remain enabled for the nightly job. |
| 39 | `.../agentcommission/application/CommissionCalculator.java` | LIMITED — policy calculation uses exact decimal arithmetic; the accounting adapter is the actual persisted credit path. |
| 40 | `.../billercatalog/application/BillerCatalogService.java` | OK — application-facing catalog contract; implementation moved outward to infrastructure. |
| 41 | `.../billerintegration/infrastructure/adapter/AquaCoAdapter.java` | LIMITED — XML external entities are disabled and timeouts are bounded; real SOAPAction/XML contract still requires provider documentation and integration tests. |
| 42 | `.../billerintegration/infrastructure/adapter/ElectroCoAdapter.java` | LIMITED — provider JSON translation and bounded timeouts are isolated; API-v2 field names, signing, and currency conversion need provider contract verification. |
| 43 | `.../billerintegration/infrastructure/adapter/TopUpNetAdapter.java` | LIMITED — acceptance is represented as asynchronous; callback routing is separate; provider contract and HMAC canonicalization require provider confirmation. |
| 44 | `backend/src/main/resources/application.yaml` | OK — configuration keys are environment-driven; YAML syntax validated. |
| 45 | `docker-compose.yml` | OK — PostgreSQL/backend/frontend topology and settlement inbox mount retained; Docker image build/runtime not executed here. |
| 46 | `docs/features.md` | LIMITED — implementation notes document current boundaries and known F-05/F-02/F-10 dependencies; should be kept synchronized with code changes. |

## Additional files introduced by the corrective refactor

- `customer/application/AgentCommissionEligibilityQuery.java`
- `customer/infrastructure/persistence/AgentCommissionEligibilityAdapter.java`
- `feeconfig/application/CommissionRateProvider.java`
- `feeconfig/infrastructure/persistence/CommissionRateQueryAdapter.java`
- `paymentprocessing/application/PaymentCommissionDetails.java`
- `paymentprocessing/application/PaymentCommissionQuery.java`
- `paymentprocessing/application/PaymentSettlementQuery.java`
- `paymentprocessing/infrastructure/persistence/PaymentCommissionQueryAdapter.java`
- `paymentprocessing/infrastructure/persistence/PaymentSettlementQueryAdapter.java`
- `wallet/application/WalletCommissionCreditPort.java`
- `wallet/infrastructure/persistence/WalletCommissionCreditAdapter.java`
- `wallet/infrastructure/persistence/WalletLedgerEntryEntity.java`
- `wallet/infrastructure/persistence/WalletLedgerEntryJpaRepository.java`
- `billerintegration/application/BillerCallbackApplicationService.java`
- `billerintegration/application/CallbackReceiptStore.java`
- `billerintegration/infrastructure/persistence/CallbackReceiptStoreAdapter.java`
- `reconciliation/application/SettlementImportUseCase.java`
- Replacement/moved infrastructure implementations for Catalog and Reconciliation.

## Remaining blockers / explicit limitations

1. **F-05 is still a skeleton** (`PaymentService` methods throw `FeatureNotImplementedException`). Therefore callbacks cannot be demonstrated end-to-end until payment lifecycle persistence/transitions are implemented.
2. **F-02 WalletService is still a contract with TODO methods.** The commission-specific wallet adapter appends an immutable commission row, but full wallet balance/hold/capture behavior is not implemented in this project state.
3. **F-10 RefundService remains a contract.** Reconciliation intentionally does not capture/release Unknown holds or perform refunds until the owning payment/wallet/refund use cases exist.
4. **F-06 integration currently runs after TopUpNet callback completion.** Other synchronous completion paths must invoke the same application contract when F-05 is implemented.
5. **Audit actor identity is incomplete.** Admin API-key authentication gives a shared deployment secret, not a real actor ID/role/reason. Do not claim full NFR-6 compliance yet.
6. **External adapters are not production-verified.** Confirm real provider request/response schemas, auth/signing, callback canonicalization, status semantics, and amount units.
7. **Automated verification is incomplete.** Only two unit-test classes exist for these features. Maven wrapper download failed in this environment, and Docker CLI was unavailable; no successful Maven compile/test or Docker build is claimed.
8. **Settlement CSV parser is intentionally simple** (four comma-separated columns); quoted CSV fields/commas and stronger import idempotency need additional handling/tests before production.

## Static checks performed

- Parsed `backend/src/main/resources/application.yaml` and `docker-compose.yml` as YAML successfully.
- Scanned feature packages for `application -> infrastructure`, `api -> infrastructure`, and domain imports of Spring/JPA; no remaining matches after the refactor.
- Confirmed settlement query is scoped by biller code through `payments -> services -> billers` join.
- Confirmed commission persistence is routed through Wallet's application contract and Wallet-owned infrastructure mapping.
