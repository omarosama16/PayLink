# NFR-3 payment throughput check

This load check sends 100 payment requests per second for one minute (6,000
requests) to the mock ElectroCo adapter. It uses 2,000 VERIFIED test customers,
each making three 10,000 EGP payments. The seeded balance includes the fixed
2.50 EGP fee for each payment; each customer stays within the 30,000 EGP daily
bill limit and the five-attempt velocity threshold.

## Use an isolated database

Do not run this against a shared or production database. Create a disposable
PostgreSQL database and start the backend pointed at it so Flyway applies the
schema before loading test data. In PowerShell, create the database and start
the backend from the `backend` directory:

```powershell
createdb -U postgres paylink_load
Set-Location backend
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/paylink_load'
$env:SPRING_DATASOURCE_USERNAME = 'postgres'
$env:SPRING_DATASOURCE_PASSWORD = '<your-local-postgres-password>'
.\mvnw.cmd spring-boot:run
```

In a second terminal at the repository root, seed the isolated database and run k6:

```powershell
psql -U postgres -d paylink_load -f backend/load-test/seed-nfr3.sql
k6 run backend/load-test/payments.k6.js
```

The test fails if requests are dropped, more than 1% fail, or any payment is
not completed. Preserve the k6 summary with the report when measuring the
100 payments/second target. Recreate the disposable database before each run;
the payment rows and balances are intentionally retained for inspection.

The repository contains the repeatable workload, but the 100 payments/second
target is not claimed as measured until this command is run on the target
machine.
