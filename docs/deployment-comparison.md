# PayLink Deployment Comparison & Rollback Runbook

## 1. One-Page Deployment Comparison

| Dimension | Local Docker Compose (Current Stack) | Cloud Virtual Machine (e.g., AWS EC2 / Azure VM) | Managed Container Service (e.g., AWS ECS Fargate / Azure Container Apps / Cloud Run) |
|---|---|---|---|
| **Topology** | Single host running `postgres:17`, `rabbitmq:4-management`, `backend` (Spring Boot), and `frontend` (Next.js) via `docker-compose.yml`. | 1–2 Linux VMs running Docker Compose or systemd services; optionally paired with managed RDS PostgreSQL. | Serverless/managed container tasks for `backend` and `frontend`, managed PostgreSQL (RDS/Cloud SQL), and managed AMQP (Amazon MQ / CloudAMQP). |
| **Estimated Monthly Cost** | **\$0** (runs on developer laptop or team self-hosted CI host; electricity/hardware already owned). | **~\$45–\$90/mo** (e.g. `t3.medium` 2 vCPU / 4 GB RAM VM ~\$30 + 30 GB EBS + optional managed DB ~\$25–\$45). | **~\$110–\$220/mo** (2 container services ~\$40–\$80 + Managed Postgres ~\$40–\$70 + Managed RabbitMQ ~\$30–\$50 + Load Balancer ~\$20). |
| **Scaling** | **Vertical only**, capped by single host CPU/RAM; zero horizontal auto-scaling. Suitable for dev, demo, and grading (~100 req/s local burst). | **Manual vertical scaling** or scripted VM cloning; single PostgreSQL node limits write throughput without external RDS replicas. | **Automatic horizontal scaling** (CPU/RPS/queue-depth based) for stateless `backend` & `frontend` containers + Multi-AZ DB read replicas. |
| **Operational Risk & Availability** | **High single-point-of-failure risk:** host reboot/sleep stops app, database, and RabbitMQ simultaneously; local disk backup is manual. | **Medium risk:** OS patching, TLS certificates, firewalling, and backup cron jobs are team-managed; single VM outage takes down stack. | **Low infrastructure risk:** automated health probes, zero-downtime rolling/blue-green deploys, automated DB backups/failover, built-in secrets manager. |
| **When to Choose** | Phase 1–2 local grading, reproducible CI verification, and developer onboarding (`docker compose up --build`). | Early MVP / small pilot with predictable traffic and a tight budget where a single ops engineer manages one server. | Production fintech launch in Egypt where regulatory uptime, zero-downtime releases, and peak bill-day spikes matter. |

---

## 2. Local CI/CD Deployment & Rollback Procedure

### Automated Local / CI Stack Deployment
On every push to `main`, `.github/workflows/ci.yml` executes:
1. **`backend` job:** `./mvnw -B clean verify` against PostgreSQL 17 (runs unit tests, 8 hard-case integration tests, and enforces >=70% JaCoCo line coverage on `features/*/domain/*`).
2. **`frontend` job:** `npm ci`, `npm run lint`, and `npm run build`.
3. **`images` job:** Builds `paylink/backend:ci` and `paylink/frontend:ci` Docker images.
4. **`deploy-and-healthcheck` job (on `main`):** Tags prior images (`:previous`), starts the full stack with `docker compose up -d --build`, and polls `http://localhost:8080/actuator/health` (`{"status":"UP"}`) and `http://localhost:3000`.

### Rollback Procedure (Verified Local / Self-Hosted Host)
If a new deployment on `main` fails health checks or introduces a regression:
1. **Restore previous Docker images** (when using tagged images) or check out the previous known-good git commit/tag (`final` or prior SHA):
   ```powershell
   docker compose down
   git checkout <previous-known-good-tag-or-sha>
   docker compose up -d --build
   ```
2. **Verify health after rollback:**
   ```powershell
   curl -fsS http://localhost:8080/actuator/health
   ```
3. **Database migration safety note:** Flyway migrations (`V1`–`V9`) are forward-only and additive (`ALTER COLUMN ... DROP NOT NULL`, `ADD COLUMN IF NOT EXISTS`). Because schema changes remain backward-compatible with the prior release, rolling back the application container does not require destructive database downgrades; if an emergency schema undo is ever required, restore from the pre-deploy `pg_dump` snapshot.
