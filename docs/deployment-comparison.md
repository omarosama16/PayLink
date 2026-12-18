# PayLink Deployment Comparison

This comparison evaluates the local Docker Compose stack against a cloud virtual machine and a managed container service. Cost levels are relative, not vendor quotes: actual monthly prices vary with region, instance size, uptime, storage, backups, network traffic, and database/broker selection.

## Options at a glance

| Dimension | Local Docker Compose | Cloud virtual machine | Managed container service |
| --- | --- | --- | --- |
| **Example topology** | One developer/team host runs PostgreSQL, RabbitMQ, backend, and frontend containers. | One Linux VM runs Compose. PostgreSQL/RabbitMQ can stay on the VM or move to separate managed services. | Backend/frontend run as managed container services; PostgreSQL and RabbitMQ use managed offerings. |
| **Recurring cost** | **Lowest cash cost** if hardware exists. Power, disk, maintenance, and backup effort remain costs. | **Low to medium.** VM uptime, storage, backups, bandwidth, monitoring, and optional managed services. | **Medium to high.** Container CPU/memory, database, broker, load balancer, logs, storage, and traffic can be separate charges. |
| **Scaling** | Mostly vertical; no automatic horizontal scaling. Services compete for host resources. | Resize or add VMs manually. Multiple app instances need routing; database and broker still need capacity planning. | Easier horizontal scaling for stateless app containers. Database, broker, quotas, and minimum task counts still need planning. |
| **Availability** | One host is a failure point; sleep, restart, disk, or network failure interrupts the stack. Backups/recovery are team-managed. | One VM is still a failure point. Team owns OS patching, firewall, TLS, monitoring, and backup recovery. | Provider manages more runtime operations and health checks. App, data, region, quota, and provider failures remain possible. |
| **Security and operations** | Protect host and backups, restrict ports, update images, and keep secrets in local configuration. | Add VM hardening, SSH access, OS updates, firewall rules, certificates, and host monitoring. | Less host maintenance; configure IAM, network rules, managed secrets, identities, and provider observability. |
| **Advantages** | Reproducible, simple, inexpensive for demos and grading. | Direct migration from Compose; control over host and deployment. | Less server maintenance; app-level scaling and managed integrations. |
| **Main trade-off** | No high availability or autoscaling; depends on one machine. | Team owns operations and recovery; multi-node availability adds cost and complexity. | Higher recurring cost and provider-specific setup; managed infrastructure does not remove app failures. |
| **Best fit** | Development, course demo, small internal use. | Small always-on pilot with an operator. | Production needs that justify managed operations and additional cost. |

## Cost model and assumptions

For a fair estimate, assume the same continuously available API/dashboard, one PostgreSQL database, one RabbitMQ broker, retained backups, and modest demo traffic. Monthly cost is the sum of:

`compute + database + broker + storage/backups + load balancer/network + monitoring/logs + operations`

Local Compose looks cheapest when the host is already owned, but labor, electricity, replacement, and backup costs remain. A VM has a visible fixed compute charge and can be economical for a small always-on service. Managed containers usually cost more because compute, database, broker, routing, logs, and backups may be separate services. Get a quote for the target region and sizing before procurement; this report does not invent dollar figures.

## Recommendation for PayLink

Use Docker Compose on a team machine for coursework, demos, and repeatable local operation. It matches the repository's four-service topology. For an always-on shared endpoint, a single cloud VM is the simplest next step, with PostgreSQL backups stored outside the VM. Choose managed containers when independent app scaling or reduced host maintenance justifies the higher cost and provider configuration.

## Current CI deployment and rollback

GitHub Actions builds/tests the backend, lints/builds the frontend, builds both images, and on pushes to `main` starts Compose on a GitHub-hosted runner. It checks `/actuator/health` and the frontend response, then removes the temporary stack. This is a deployment smoke check, not a persistent team-host deployment. A persistent deployment needs a maintained team host or self-hosted runner and a job configured to deploy there.

On a persistent Compose host, record the known-good commit and back up PostgreSQL before deployment. If health checks fail, return to that commit, rebuild, restart, and verify backend health:

```bash
git checkout <known-good-commit>
docker compose up -d --build
curl -fsS http://localhost:8080/actuator/health
```

Review Flyway migration compatibility before rolling back application code. If the previous version cannot work with the migrated schema, restore the pre-deployment database backup using the team's recovery procedure. The ephemeral CI job has no retained release to roll back to.
