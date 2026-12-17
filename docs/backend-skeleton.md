# PayLink Backend Feature Structure

The backend uses package-per-feature. Each feature keeps its API, application,
domain, and infrastructure concerns together so work can be assigned by feature.

## Feature ownership

The agreed assignment uses the stable feature IDs in [`features.md`](features.md).
Ownership below is by feature, not by individual Java package; cross-feature
contracts remain shared and must be reviewed by the owning teammates.

| Owner | Assigned features | Main packages / responsibilities |
|---|---|---|
| Mohamed | F-02, F-05, F-10, F-13 | `wallet`, `paymentprocessing`, `refund`, `audit`; wallet ledger, payment lifecycle/idempotency, failed-payment release and Unknown guard, audit and payment lookup/reporting |
| Omar | F-03, F-06, F-09, F-12 | `billercatalog`, `agentcommission`, `billerintegration`, `reconciliation`; catalog, agent commission, biller protocols/callbacks, settlement matching |
| Youssef | F-01, F-04, F-07, F-08, F-11 | `customer`, `billinquiry`, `fraudchecks`, `feeconfig`, `notifications`; accounts, inquiry quote, risk checks, fees/configuration, notification delivery/retries |

Feature IDs and requirement traceability are defined in [`features.md`](features.md).

These are ownership boundaries for parallel implementation, not separate deployable
services. Coordinate changes to shared contracts through pull requests.

## Package layout

Feature packages live under `com.paylink.backend.features`:

```text
features/
├── paymentprocessing/
│   ├── api/
│   │   └── dto/
│   ├── application/
│   ├── domain/
│   └── infrastructure/
│       └── persistence/
├── wallet/
├── customer/
├── billercatalog/
├── billinquiry/
├── agentcommission/
├── fraudchecks/
├── feeconfig/
├── billerintegration/
├── refund/
├── notifications/
├── reconciliation/
└── audit/

shared/
├── api/
└── exception/
```

Each feature has the same layer package structure. A layer may remain empty when that
feature has no corresponding responsibility; do not add a controller or repository
just to fill a folder.

- `api`: REST controllers and request/response DTOs. Controllers validate and
  translate HTTP; they do not contain business rules.
- `api/dto`: feature-specific HTTP request/response contracts. Keep DTOs inside their
  feature; do not expose persistence entities or reuse domain models as API payloads.
  Add this package when a feature has an API DTO; internal features do not need an
  empty DTO package.
- `application`: use cases, transaction boundaries, and orchestration.
- `domain`: framework-free business models, policies, enums, and ports.
- `infrastructure.persistence`: JPA entities, Spring Data repositories, and mappers.
- `infrastructure`: external HTTP clients, message providers, and integration adapters.
- `shared.api`: global REST error response and `@RestControllerAdvice`.
- `shared.exception`: API-safe application exceptions shared by features.

## Persistence boundary

The SQL schema is in `backend/src/main/resources/db/migration/V1__initial_schema.sql`.
JPA entities are persistence models; they are not domain entities. The initial
`PaymentEntity`, `PaymentJpaRepository`, and `PaymentMapper` demonstrate the boundary.
Apply the same pattern for persistent aggregates when implementing each feature.

## Feature implementation map

These are implementation contracts, not completed business behavior. Each method
marked TODO has a short requirement above it in source. Implement and test a feature
as a unit; do not add placeholder controllers or repositories just to populate layers.

| Feature | Main implementation work |
|---|---|
| `customer` | Register BASIC customers with an empty wallet; support verification and account blocking; enforce phone uniqueness |
| `wallet` | Append-only ledger; derive available/held balances; atomic hold, capture, release, and top-up |
| `billercatalog` | List active billers/services and support audited admin create/update/disable |
| `billinquiry` | Validate account fields, call the biller adapter, calculate and return amount/fee/total quote |
| `paymentprocessing` | Idempotent creation, legal state transitions, holds, callbacks, timeout/Unknown handling and bounded retries |
| `feeconfig` | Select configured fee strategies and load audited runtime configuration changes |
| `fraudchecks` | Fail-fast checks for blocked account, single-payment/daily limits, and payment velocity |
| `billerintegration` | Isolated protocol adapters, normalized outcomes, authenticated/deduplicated callbacks |
| `agentcommission` | Credit 40% of the service fee once, only after completion; reverse it on an approved refund |
| `notifications` | SMS/PUSH delivery, isolated asynchronous dispatch and up to three configured retries |
| `reconciliation` | Match settlement rows and report discrepancies; never auto-refund unresolved Unknown payments |
| `refund` | Phase 2 support-reviewed refund request and full ledger/commission reversal on approval |
| `audit` | Record who/when/why for every money movement and admin action |

DTOs currently exist for the Payment API under
`paymentprocessing/api/dto`. Other features should add DTOs in their own
`<feature>/api/dto` package when their API boundary is introduced.

## Global API error handling

`shared/api/GlobalExceptionHandler` maps validation failures to `400`, missing
resources to `404`, database conflicts to `409`, scaffolded operations to `501`, and
unexpected server errors to a generic `500` response. Unexpected errors are logged
with request path and stack trace; internal exception details are not returned to the
client.

## Notifications implementation TODO map

The Notifications feature is event-driven and does not need a public REST controller
for the current requirements.

| File / type | What remains to implement |
|---|---|
| `domain/Notification` | Create PENDING deliveries, increment failed attempts, and transition to SENT or UNDELIVERED |
| `domain/NotificationRetryPolicy` | Validate configured retry limit/delays and decide whether/when to retry; configure the required three retries |
| `domain/PaymentEventListener` | Observe completed/failed payment outcomes without coupling payment processing to provider calls |
| `application/NotificationEventListener` | Publish/forward events asynchronously after the payment transaction commits |
| `application/NotificationService` | Resolve recipient, create separate SMS/PUSH deliveries, send, persist outcomes, and schedule retries |
| `application/NotificationRetryCommand` | Execute one idempotent retry for the notification identified by the command |
| `domain/NotificationProvider` | Port for provider delivery; infrastructure adapters will implement it per channel |
| `domain/NotificationRepository` | Persistence port used by the application service |
| `infrastructure/persistence/*` | Map the existing `notifications` table and implement the repository port |

Important pending contract: the current payment failure event has no explicit failure
reason, although US-12/US-22 require a clear reason in the customer message. Add that
reason to the event contract before implementing failure templates. Retry delays are
not specified in the assignment; configure them rather than hard-coding invented
values. SMS/PUSH delivery failure must never change a Completed or Refunded payment.

Wallet balances must always be derived from append-only ledger entries; never add a
stored available or held balance. Wallet writes lock the wallet row and append the
ledger entry with its audit record in one database transaction. Payment outcome
updates lock the payment row and commit ledger movements and state transitions in
the same transaction.

## Current implementation status

The wallet read/top-up routes, ledger persistence, audit persistence, payment lookup
and outcome handling, Unknown status re-query operation, refund review workflow,
and daily totals query are implemented. Payment state transitions and wallet
balances are derived from domain records.

Payment creation through the REST controller still needs a composition adapter that
resolves customer and catalog data, current fees, fraud policies, and the selected
biller adapter. Those dependencies are owned by the customer/catalog, fee/fraud,
and biller integration features; the `PaymentService.createAndProcessPayment`
entry point accepts them after resolution. The retry policy and command need a
runtime scheduler to enqueue the configured attempts. Admin report exposure also
needs the project's authentication/authorization policy. These are integration
gaps, not implemented behavior.
