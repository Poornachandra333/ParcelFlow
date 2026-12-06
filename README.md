# ParcelFlow

ParcelFlow is a distributed logistics platform for booking shipments, calculating indicative prices, assigning delivery partners, recording shipment milestones, and managing delivery accountability. It is organized as independently deployable Spring Boot services with a JavaScript/React portal for each user role.

## What is implemented

| Component | Responsibility | Port (local) | Storage |
| --- | --- | ---: | --- |
| Identity Service | Customer registration, login, signed JWTs, identity lookup for administrators | 8081 | MySQL 8 `identity_db` |
| Shipment Service | Shipment booking and customer/admin shipment queries | 8082 | MySQL 8 `shipment_db` |
| Pricing Service | Environment-configurable zone and weight quotes | 8083 | Stateless |
| Dispatch Service | Partner profiles, verification, assignments and assignment history | 8084 | MySQL 8 `dispatch_db` |
| Tracking Service | Authorized shipment timeline and partner status events | 8085 | MySQL 8 `tracking_db` |
| Accountability Service | Hashed one-time delivery codes, proof metadata, disputes and audit records | 8086 | MySQL 8 `accountability_db` |
| Notification Service | In-app notifications and partner-triggered shipment updates | 8087 | MySQL 8 `notification_db` |
| API Gateway | Routes APIs and applies the portal-origin CORS allowlist | 8088 (host) | Stateless |
| Customer Portal | Customer registration, quotes, booking, shipment list, tracking and inbox | 5173 | Browser session |
| Admin Portal | Shipment operations, partner onboarding/dispatch, disputes and notifications | 5174 | Browser session |
| Delivery Partner Portal | Assignments, shipment details, tracking events, delivery code/proof and inbox | 5175 | Browser session |

These are implemented code paths, not a claim of production deployment. Maven packaging and portal builds have been verified; live MySQL, Docker Compose startup, and cross-service browser/API flows still require runtime verification in an environment with Docker and configured credentials.

## Architecture and security

- Each stateful service owns its schema, Flyway history, and application database account. No service reads another service's tables.
- Identity issues HS256 JWTs with issuer `parcelflow-identity`, numeric `uid`, and a `roles` string array. Downstream APIs validate signatures, issuer and expiration. IDs and roles come only from the verified token.
- Public registration creates `CUSTOMER` accounts only. Privileged roles require trusted provisioning; Dispatch separately verifies partner eligibility and activation.
- Customers can only access their own shipments. Admin APIs are role-protected, and partner actions are scoped to active assignments.
- Passwords are BCrypt hashes. The Accountability Service stores delivery-code hashes, enforces expiry and attempt limits, and requires a verified code before tracking can become `DELIVERED`.
- The Gateway routes requests but does not replace service-level authorization. Its CORS allowlist is configured for the three local portals.
- The browser stores access tokens in `sessionStorage`; production deployments should assess a same-site secure-cookie/BFF design and stronger XSS controls.
- The current notification service is an in-app inbox; it does not send email or SMS. Proof records are metadata only; no photo/file upload is implemented.

See [architecture](docs/architecture.md) and [workflows](docs/workflows.md) for boundaries, authorization and current limitations.

## Technology

- Java 21, Spring Boot 3.5, Maven, Spring Security, Spring Data JPA/Hibernate
- MySQL 8, MySQL Connector/J and Flyway
- JWT resource-server validation and BCrypt password hashing
- Spring Cloud Gateway
- JavaScript, React, Vite, Tailwind CSS and Nginx
- Dockerfiles and a Docker Compose foundation; Kafka and Redis are not dependencies

## Prerequisites

- Java 21 and Maven 3.9+
- Node.js 20+ and npm for portal development
- MySQL 8 for running stateful services outside Compose, or Docker Engine with Compose for the full local stack

Never use PostgreSQL. Do not put database passwords or JWT secrets in source files or commit `.env`.

## Local configuration

### Full stack with Docker Compose

1. Copy `.env.example` to `.env`.
2. Replace every placeholder with independently generated, high-entropy values. Use a JWT secret with at least 32 random bytes; each database password and the MySQL root password must contain at least 32 letters, digits, underscores, or hyphens.
3. Keep `.env` local; it is ignored by Git.
4. Start the stack:

   ```powershell
   docker compose up --build -d
   ```

Compose provisions six service-owned schemas and users in MySQL 8, applies Flyway migrations during service startup, and retains data in the `parcelflow-mysql-data` volume. Use `docker compose down` to stop it. Do not use `docker compose down -v` unless you deliberately intend to delete the database volume.

Check service health through the Gateway at `http://localhost:8088/actuator/health` and individual services on ports 8081–8087. The Gateway and all service health endpoints expose health only. Compose maps the Gateway's internal port 8080 to host port 8088.

The database provisioner is idempotent for schemas, but it sets each service account password from the current `.env` values on startup. Keep those values stable for an existing local data volume or coordinate a credential rotation.

### Individual local services

For running services outside Compose, provision `identity_db`, `shipment_db`, `dispatch_db`, `tracking_db`, `accountability_db`, and `notification_db` in a local MySQL 8 instance. Create one application account per database with privileges limited to that schema and the DDL privileges required by Flyway. Configure the service-specific variables shown in each service README.

Generate one shared `IDENTITY_JWT_SECRET` for all services, set `IDENTITY_JWT_ISSUER=parcelflow-identity`, and supply both through process environment variables. The same secret must be used by Identity and every token-consuming service. See the service guides for ports, variables and local launch commands.

## Build and checks

From the repository root, package each Java service without running tests:

```powershell
$services = @(
  'identity-service', 'shipment-service', 'pricing-service', 'dispatch-service',
  'tracking-service', 'accountability-service', 'notification-service', 'api-gateway'
)
foreach ($service in $services) {
  mvn.cmd -DskipTests package -f "services\$service\pom.xml"
  if ($LASTEXITCODE -ne 0) { throw "Build failed: $service" }
}
```

Build and run the focused role-access checks for each portal:

```powershell
foreach ($portal in @('customer-portal', 'admin-portal', 'delivery-partner-portal')) {
  npm.cmd ci --prefix "frontend\$portal"
  if ($LASTEXITCODE -ne 0) { throw "Install failed: $portal" }
  npm.cmd run build --prefix "frontend\$portal"
  if ($LASTEXITCODE -ne 0) { throw "Build failed: $portal" }
  npm.cmd test --prefix "frontend\$portal"
  if ($LASTEXITCODE -ne 0) { throw "Tests failed: $portal" }
}
```

The backend has no JUnit, Mockito, or Testcontainers suite. Passing a package/build is not evidence that MySQL migrations, external service calls, or the full UI workflow work at runtime.

## Current API surface

All API paths are available through the Gateway at `http://localhost:8088` and directly on the service ports.

| Service | API |
| --- | --- |
| Identity | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`, admin-only `GET /api/admin/users/{id}` |
| Shipment | `POST /api/shipments`, `GET /api/shipments`, `GET /api/shipments/{id}`, admin-only `GET /api/admin/shipments[/{id}]` |
| Pricing | Customer-only `POST /api/pricing/quote` |
| Dispatch | Admin partner onboarding/verification and shipment assign/reassign/cancel under `/api/admin/partners` and `/api/admin/dispatch`; own assignment reads and accept/reject under `/api/partner/assignments` |
| Tracking | Authorized `GET /api/tracking/shipments/{shipmentId}`; assigned partner `POST /api/tracking/shipments/{shipmentId}/events` |
| Accountability | Delivery code, proof metadata and disputes under `/api/accountability`; admin dispute review |
| Notifications | User inbox at `/api/notifications`; admin inbox at `/api/admin/notifications`; partner updates are checked against active Dispatch and Tracking records |

See service READMEs for request fields and role requirements.

## Known limitations and next work

- No live runtime, deployment or cross-service end-to-end verification is claimed in this environment.
- Pricing uses configurable delivery zones rather than live carrier tariffs or map distance; quotes are not persisted.
- Identity role provisioning for ADMIN and DELIVERY_PARTNER remains a trusted operational task.
- Accountability proof is metadata only; OTP delivery is returned to the authenticated customer API caller, not sent through an external channel.
- Notifications are in-app only. There is no email/SMS provider, Kafka or Redis.
- Portals are functional foundations, not a polished production UI. There is no browser end-to-end suite.
- Production hardening still needs secrets management, database migration/runtime account separation, rate limiting, structured observability, backup/restore drills, and an external identity/role-provisioning process.

## Repository layout

```text
services/
  identity-service/
  shipment-service/
  pricing-service/
  dispatch-service/
  tracking-service/
  accountability-service/
  notification-service/
  api-gateway/
frontend/
  shared/
  customer-portal/
  admin-portal/
  delivery-partner-portal/
docker/mysql/
docs/
compose.yaml
```
