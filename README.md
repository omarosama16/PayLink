# PayLink

[![PayLink CI](https://github.com/omarosama16/PayLink/actions/workflows/ci.yml/badge.svg)](https://github.com/omarosama16/PayLink/actions/workflows/ci.yml)

PayLink is a Java 21, Spring Boot 4.2, PostgreSQL 17, RabbitMQ, and Next.js bill-payment and digital wallet application.

## Test coverage

Backend CI generates a JaCoCo report for feature domain classes and biller adapters. The CI run summary displays the exact combined line-coverage percentage; the 70% coverage gate applies to feature domain classes.

Open the [latest CI run](https://github.com/omarosama16/PayLink/actions/workflows/ci.yml), check the **Backend Build and Tests** job summary for the percentage, or download the `backend-coverage` artifact and open `index.html` for class-level details.

## Run with Two Commands

Install and start Docker Desktop, then clone and launch the entire stack (PostgreSQL, RabbitMQ, Spring Boot backend, and Next.js dashboard):

```powershell
git clone <repository-url> && cd PayLink
docker compose up -d --build
```

No `.env` file is required for a local demo; Compose uses development defaults and applies all Flyway database migrations (`V1`–`V15`) automatically.
* **Dashboard:** <http://localhost:3000>
* **Backend & Swagger OpenAPI:** <http://localhost:8080/swagger-ui.html>
* **Health Check:** <http://localhost:8080/actuator/health>
* **RabbitMQ Management UI:** <http://localhost:15672>

To customize local values, copy `.env.example` to `.env` before starting. Keep `.env` untracked and use unique credentials in non-local environments.

## Sign in and use the app

Register a customer using `POST /api/customers` with `name`, `phone`, and a password of at least 8 characters. Sign in with that phone number and password. Customers access their own wallet and payments; staff roles have separate permissions.

Local staff accounts (`admin` and `support`) are seeded into PostgreSQL by Flyway migration V14. Their development credentials are documented in `PAYLINK_LOCAL_CREDENTIALS.txt`; passwords are stored as BCrypt hashes. Admin manages billers, fees, and settlement reconciliation; support reviews refunds and manages account blocks.

Sign-in is verified by the backend. The frontend keeps the encrypted session in an HttpOnly, eight-hour cookie and restores the current user profile on refresh. Set a unique `PAYLINK_SESSION_SECRET` outside local development.

Postman requests are in [`docs/endpoints-test.postman_collection.json`](docs/endpoints-test.postman_collection.json).

## Rollback

If a deployment on `main` fails `/actuator/health` verification:

```powershell
docker compose down
git checkout <previous-known-good-tag-or-sha>
docker compose up -d --build
```

## Documentation

* Project Brief: [`PayLink Year Work Project - Student Brief.md`](PayLink%20Year%20Work%20Project%20-%20Student%20Brief.md)
* Requirements & Design: [`docs/requirements.md`](docs/requirements.md), [`docs/design/architecture.md`](docs/design/architecture.md), [`docs/design/design-patterns.md`](docs/design/design-patterns.md), [`docs/design/quality-analysis.md`](docs/design/quality-analysis.md)
* Architecture Decision Records: [`docs/adr/`](docs/adr/)
* Change Request (ElectroCo v2): [`docs/change-requests/electroco-v2.md`](docs/change-requests/electroco-v2.md)
* Deployment Comparison & Runbook: [`docs/deployment-comparison.md`](docs/deployment-comparison.md)
* Prompt Log & Final Report: [`docs/prompt-log.md`](docs/prompt-log.md), [`docs/final-report.md`](docs/final-report.md)

## License

MIT License
