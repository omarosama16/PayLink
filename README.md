# PayLink

PayLink is a Java 21, Spring Boot, PostgreSQL, and Next.js bill-payment and wallet application.

## Run with Docker Compose

Install and start Docker Desktop, then run from the repository root:

```powershell
docker compose up --build
```

No environment file is required for a local demo; Compose uses development defaults and applies database migrations automatically. The dashboard is at <http://localhost:3000>, and the backend is at <http://localhost:8080>.

To customize local values, copy `.env.example` to `.env` before starting. The checked-in values are for local development only. Do not use them for a public deployment; configure unique passwords and a callback secret. Keep `.env` untracked.

## Sign in and use the app

Register a customer using `POST /api/customers` with `name`, `phone`, and a password of at least 8 characters. Sign in with that phone number and password. Customers can access their own wallet and payments; staff roles have separate permissions.

The local staff accounts are `admin` and `support`, using the values in `.env.example`. Admin manages billers, fees, and reconciliation. Support reviews refunds and manages account blocks.

Postman requests are in `docs/endpoints-test.postman_collection.json`.

## Documentation

See `docs/` and `PayLink Year Work Project - Student Brief.md` for requirements and design. The project diagrams and phase report are also in the repository.

## License

MIT License
