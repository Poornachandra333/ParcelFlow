# ParcelFlow

**ParcelFlow is a distributed logistics and shipment-tracking platform** that connects customer booking, operations dispatch, delivery-partner workflows, shipment tracking, and delivery accountability through independently deployable services.

ParcelFlow addresses a common logistics coordination problem: shipment details, assignment decisions, delivery milestones, customer updates, and proof of delivery often live in separate tools. It brings these responsibilities together behind a role-aware API and three focused web portals, while keeping stateful service data independently owned.

> **Project status:** This is a local portfolio project, not a production deployment. The local Docker Compose stack and cross-service workflow were manually verified on 2026-12-06 with synthetic data. Verification details and production limitations are listed below.

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Technology](#technology)
- [Run locally](#run-locally)
- [API overview](#api-overview)
- [Verification status](#verification-status)
- [Limitations and future work](#limitations-and-future-work)
- [Repository layout](#repository-layout)

## Features

| Component | Responsibility | Port (Compose) | Storage |
| --- | --- | ---: | --- |
| Identity Service | Customer registration, login, signed JWTs, identity lookup for administrators | 8081 (internal) | MySQL 8 `identity_db` |
| Shipment Service | Shipment booking and customer/admin shipment queries | 8082 (internal) | MySQL 8 `shipment_db` |
| Pricing Service | Environment-configurable zone and weight quotes | 8083 (internal) | Stateless |
| Dispatch Service | Partner profiles, verification, assignments and assignment history | 8084 (internal) | MySQL 8 `dispatch_db` |
| Tracking Service | Authorized shipment timeline and partner status events | 8085 (internal) | MySQL 8 `tracking_db` |
| Accountability Service | Hashed one-time delivery codes, proof metadata, disputes and audit records | 8086 (internal) | MySQL 8 `accountability_db` |
| Notification Service | In-app notifications and partner-triggered shipment updates | 8087 (internal) | MySQL 8 `notification_db` |
| API Gateway | Routes APIs and applies the portal-origin CORS allowlist | 8088 -> 8080 | Stateless |
| Customer Portal | Customer registration, quotes, booking, shipment list, tracking and inbox | 5173 -> 80 | Browser session |
| Admin Portal | Shipment operations, partner onboarding/dispatch, disputes and notifications | 5174 -> 80 | Browser session |
| Delivery Partner Portal | Assignments, shipment details, tracking events, delivery code/proof and inbox | 5175 -> 80 | Browser session |

Only the Gateway and portal ports are published to the host; backend ports are internal to the Compose network.

### Customer experience

- Register and sign in; public registration creates the `CUSTOMER` role.
- Request an indicative price quote and book a shipment.
- View owned shipments, tracking timelines, delivery-code status, disputes, and in-app notifications.

### Operations and delivery

- Administrators review shipments, onboard and verify delivery-partner profiles, assign or reassign work, and review dispatch history, disputes, and notifications.
- Delivery partners view and accept their own assignments, record shipment milestones, verify delivery codes, submit proof metadata, and request shipment-update notifications.
- The owning service validates roles and ownership; the API Gateway routes requests but is not the authorization authority.

### Screenshot

The following genuine screenshot was captured from the running Customer Portal with a synthetic local booking:

![ParcelFlow customer shipment detail with synthetic demo data](docs/screenshots/customer-shipment-detail.png)

See [docs/screenshots/README.md](docs/screenshots/README.md) for safe screenshot guidance and other recommended captures.

## Architecture

```text
Customer Portal ─┐
Admin Portal ─────┼──> API Gateway ──> Identity, Shipment, Pricing,
Partner Portal ───┘                   Dispatch, Tracking, Accountability,
                                      and Notification services

Stateful services ──> individually owned MySQL 8 schemas
Service integrations ──> synchronous REST over the private Compose network
```

- Eight Spring Boot services separate identity, booking, pricing, dispatch, tracking, accountability, notifications, and API routing.
- Each stateful backend owns one MySQL schema, Flyway migrations, and a dedicated application account. Pricing and Gateway are stateless.
- Dispatch, Tracking, Accountability, and Notification call required service APIs over bounded synchronous REST requests. Services do not read one another's tables.
- Compose attaches each stateful service to its own database network. The MySQL container is not published to a host port by this Compose file.
- There is no Kafka, Redis, service registry, shared cross-service transaction, email/SMS provider, or carrier integration.

See [docs/architecture.md](docs/architecture.md) for service boundaries, data ownership, security, ports, and limitations; see [docs/workflows.md](docs/workflows.md) for role-based workflows.

## Authentication and security

- Identity issues HS256 JWTs with issuer `parcelflow-identity`, numeric `uid`, and a `roles` string array. Downstream APIs validate signatures, issuer and expiration. IDs and roles come only from the verified token.
- Public registration creates `CUSTOMER` accounts only. Privileged roles require trusted provisioning; Dispatch separately verifies partner eligibility and activation.
- Customers can only access their own shipments. Admin APIs are role-protected, and partner actions are scoped to active assignments.
- Passwords are BCrypt hashes. The Accountability Service stores delivery-code hashes, enforces expiry and attempt limits, and requires a verified code before tracking can become `DELIVERED`.
- The Gateway routes requests but does not replace service-level authorization. Its CORS allowlist is configured for the three local portals.
- The browser stores access tokens in `sessionStorage`; production deployments should assess a same-site secure-cookie/BFF design and stronger XSS controls.
- The current notification service is an in-app inbox; it does not send email or SMS. Proof records are metadata only; no photo/file upload is implemented.

See [architecture](docs/architecture.md) and [workflows](docs/workflows.md) for service boundaries, authorization, and limitations.

## Technology

- Java 21, Spring Boot 3.5, Maven, Spring Security, Spring Data JPA/Hibernate
- MySQL 8, MySQL Connector/J and Flyway
- JWT resource-server validation and BCrypt password hashing
- Spring Cloud Gateway
- JavaScript, React, Vite, Tailwind CSS and Nginx
- Dockerfiles and Docker Compose for local deployment; Kafka and Redis are not dependencies

## Prerequisites

- Java 21 and Maven 3.9+
- Node.js 20+ and npm for portal development
- MySQL 8 for running stateful services outside Compose, or Docker Engine with Compose for the full local stack

Never use PostgreSQL. Do not put database passwords or JWT secrets in source files or commit `.env`.

## Run locally

### Full stack with Docker Compose

1. Copy `.env.example` to `.env`.
2. Replace every placeholder with independently generated, high-entropy values. Use a JWT secret with at least 32 random bytes; each database password and the MySQL root password must contain at least 32 letters, digits, underscores, or hyphens.
3. Keep `.env` local; it is ignored by Git.
4. Validate and start the stack:

   ```powershell
   docker compose config --quiet
   docker compose up --build -d --wait --wait-timeout 420
   docker compose ps
   ```

Compose provisions six service-owned schemas and users in MySQL 8, applies Flyway migrations during service startup, and retains data in the `parcelflow-mysql-data` volume. Use `docker compose down` to stop it. Do not use `docker compose down -v` unless you deliberately intend to delete the database volume.

Check the Gateway health endpoint at `http://localhost:8088/actuator/health`. Compose probes the backend health endpoints internally. The Gateway and service health endpoints expose health only. Compose maps the Gateway's internal port `8080` to host port `8088`; backend ports are not published to the host.

The provisioner creates schemas if absent, but unconditionally sets each application account password from the current `.env` values whenever it runs. Keep those values stable for an existing local volume, or deliberately coordinate a credential rotation before changing them. `docker compose down` preserves the volume; `docker compose down -v` deletes it.

### Portal URLs

- Customer: [http://localhost:5173](http://localhost:5173)
- Admin: [http://localhost:5174](http://localhost:5174)
- Delivery Partner: [http://localhost:5175](http://localhost:5175)

### Individual local services

For running services outside Compose, provision `identity_db`, `shipment_db`, `dispatch_db`, `tracking_db`, `accountability_db`, and `notification_db` in a local MySQL 8 instance. Create one application account per database with privileges limited to that schema and the DDL privileges required by Flyway. Configure the service-specific variables shown in each service README.

Generate one shared `IDENTITY_JWT_SECRET` for all services, set `IDENTITY_JWT_ISSUER=parcelflow-identity`, and supply both through process environment variables. The same secret must be used by Identity and every token-consuming service. See the service guides for ports, variables and local launch commands.

Service-specific guides: [Identity](services/identity-service/README.md), [Shipment](services/shipment-service/README.md), [Pricing](services/pricing-service/README.md), [Dispatch](services/dispatch-service/README.md), [Tracking](services/tracking-service/README.md), [Accountability](services/accountability-service/README.md), [Notification](services/notification-service/README.md), and [API Gateway](services/api-gateway/README.md). Portal setup is documented in [frontend/README.md](frontend/README.md).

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

## API overview

Use the Gateway base URL `http://localhost:8088` for browser and client requests. In Compose, backend service ports are internal; when running a service separately, its direct port is listed in the table above.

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

## Verification status

The local deployment verification recorded on **2026-12-06** used synthetic demo accounts and shipment data. It confirmed MySQL 8 startup and Flyway history for six stateful schemas; health responses from all eight backend services; HTTP availability and authenticated role navigation in all three portals; and the customer-to-delivery flow across registration/login, quote, shipment ownership, partner onboarding/assignment/acceptance, tracking, delivery-code verification, proof metadata, dispatch history, and notification delivery. These are local development results, not a production-readiness or performance claim.

A separate Customer Portal browser check during this release documentation completed registration, login, and shipment booking. The screenshot above contains only synthetic data. Maven and frontend builds were not repeated for this documentation/deployment-only release review.

## Limitations and future work

- Pricing uses configurable delivery zones rather than live carrier tariffs or map distance; quotes are not persisted.
- Identity role provisioning for ADMIN and DELIVERY_PARTNER remains a trusted operational task.
- Accountability proof is metadata only; OTP delivery is returned to the authenticated customer API caller, not sent through an external channel.
- Notifications are in-app only. There is no email/SMS provider, Kafka or Redis.
- Portals are functional foundations, not a polished production UI. There is no browser end-to-end automation suite.
- Production hardening still needs managed secrets, separate migration/runtime credentials, rate limiting, structured observability, backup/restore drills, trusted role provisioning, and stronger browser session/XSS protections.
- Future product work could add carrier integrations, distance-aware quotes, real-time location updates, and email/SMS delivery after requirements and operational dependencies are defined.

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
  screenshots/
compose.yaml
.env.example
```
