# ParcelFlow Architecture

## System overview

ParcelFlow is a multi-service logistics application. Each backend is an independently built Spring Boot application. The API Gateway provides a single browser-facing route, while services remain responsible for validating JWTs and enforcing their own authorization rules.

```text
Customer, Admin, Delivery Partner portals
                  |
             API Gateway
       /       |       |       \
  Identity  Shipment  Pricing  Dispatch
                               /   |   \
                         Tracking Accountability Notification
```

The arrows describe HTTP integrations, not shared transactions. Each stateful service owns its schema, Flyway migrations, and application database user. No service reads another service's tables.

The local Compose deployment was manually verified on 2026-12-06 using synthetic data. All eight backend health endpoints returned `UP`, MySQL 8 and the six stateful schemas were healthy/migrated, all three portals were reachable and authenticated, and the customer-to-delivery REST workflow completed. This is local runtime evidence, not a production deployment or security certification.

## Service responsibilities

| Service | Port | Owns | Database |
| --- | ---: | --- | --- |
| Identity | 8081 | Customer accounts, password hashes, login, signed tokens | `identity_db` |
| Shipment | 8082 | Shipment booking and customer/admin shipment queries | `shipment_db` |
| Pricing | 8083 | Configurable, stateless price quotes | None |
| Dispatch | 8084 | Partner profiles, verification, assignments, assignment attempts and shipment snapshot for assigned partners | `dispatch_db` |
| Tracking | 8085 | Shipment status events and role-scoped timelines | `tracking_db` |
| Accountability | 8086 | Hashed one-time delivery codes, proof metadata, disputes and audit records | `accountability_db` |
| Notification | 8087 | In-app notifications and partner-triggered shipment update records | `notification_db` |
| API Gateway | 8088 host / 8080 container | HTTP routing and browser-origin CORS policy | None |

The Customer, Admin and Delivery Partner React applications are JavaScript/Vite portals on host ports 5173, 5174 and 5175. In Compose they are static Nginx containers.

## Service communication

- Dispatch calls Identity to check the role of a partner being onboarded and Shipment to validate shipments before assignment. It forwards the caller's validated bearer token.
- Tracking calls Shipment and Dispatch for customer/admin ownership or partner assignment checks. It calls Accountability before accepting a `DELIVERED` event.
- Accountability checks Shipment ownership and Dispatch assignment before handling customer/partner actions.
- Notification checks Identity for admin-recipient validation and calls Dispatch and Tracking to ensure a partner notification corresponds to that partner's latest persisted event and active assignment.
- The Gateway routes `/api/**` requests to their owners. Authorization still happens in each service. Only the Gateway is intended to receive browser traffic.
- REST clients have bounded connect/read timeouts. Non-loopback HTTP service URLs are rejected unless the explicit `PARCELFLOW_ALLOW_INTERNAL_HTTP` setting is enabled for an isolated internal network. Compose enables that setting only on its backend network.

There is no Kafka, Redis, service registry, shared database transaction, or email/SMS provider. Partner status changes and their in-app notification are separate HTTP requests; no event broker guarantees delivery.

## Authentication and authorization

Identity signs HS256 access tokens using the UTF-8 bytes of `IDENTITY_JWT_SECRET` (at least 32 bytes). Tokens carry issuer `parcelflow-identity` by default, an email subject, numeric `uid`, `name`, a `roles` string array, issue time and expiry. All token-consuming services must receive the same secret and issuer and validate the signature, issuer and time claims.

Public registration always creates a `CUSTOMER`. ADMIN and DELIVERY_PARTNER identity roles require trusted operational provisioning. Dispatch independently verifies and activates a partner profile.

- Customers can only access shipments and timelines owned by their signed `uid`.
- Admin routes require `ADMIN`.
- Partner assignment and tracking operations require a signed `DELIVERY_PARTNER` identity and an active assignment for that same user.
- Client-supplied user IDs or roles never determine the acting identity.
- Passwords are stored as BCrypt hashes. Delivery codes are hashed, expire, and have a limited verification-attempt count.

The Gateway allows only the configured customer/admin/partner portal origins, methods and headers. Credentials are not sent as cross-origin cookies. Portals currently keep access tokens in `sessionStorage`; production deployments should assess a same-site secure-cookie/BFF design and further XSS controls.

## Data ownership

```text
identity_db       identity accounts and password hashes
shipment_db       shipment bookings
dispatch_db       partner profiles and assignment records/history
tracking_db       shipment events
accountability_db delivery-code hashes, proof metadata, disputes, audit records
notification_db   per-user in-app notifications
```

Pricing and Gateway are stateless. Cross-service IDs are opaque identifiers; there are no cross-database foreign keys. Compose uses a persistent MySQL 8 volume and separate per-service DB networks/users. The provisioning script uses `CREATE DATABASE IF NOT EXISTS` and does not drop schemas or records. It updates app-user passwords to the current local `.env` values on startup.

Flyway owns schema creation and Hibernate validates mappings (`ddl-auto: validate`). Current app DB users need Flyway DDL privileges. For production, separate migration credentials from runtime credentials and use a managed secrets provider.

## Ports and health

| Component | Port | Compose host exposure | Health endpoint |
| --- | ---: | --- | --- |
| Identity | 8081 (container) | Internal only | `/actuator/health` |
| Shipment | 8082 (container) | Internal only | `/actuator/health` |
| Pricing | 8083 (container) | Internal only | `/actuator/health` |
| Dispatch | 8084 (container) | Internal only | `/actuator/health` |
| Tracking | 8085 (container) | Internal only | `/actuator/health` |
| Accountability | 8086 (container) | Internal only | `/actuator/health` |
| Notification | 8087 (container) | Internal only | `/actuator/health` |
| Gateway | 8080 (container) | 8088 | `/actuator/health` |

Compose publishes only the Gateway and three portal containers to the host. Backend health probes run inside their containers; callers on the host use the Gateway at `http://localhost:8088`.

## Technology

- Java 21, Spring Boot 3.5, Maven
- Spring Web, Spring Security OAuth2 Resource Server, Spring Data JPA/Hibernate
- MySQL 8, MySQL Connector/J, Flyway, Actuator
- HS256 JWTs and BCrypt
- Spring Cloud Gateway
- JavaScript, React, Vite, Tailwind CSS, Axios and Nginx
- Dockerfiles and Docker Compose for a local multi-service topology

## Boundaries and limitations

- Pricing is illustrative, zone-based and configuration-driven; it does not calculate map distance or persist quotes.
- Tracking records milestones, but there is no GPS stream or event broker.
- The delivery code is returned to the authenticated customer caller; no SMS/email sender exists.
- Proof is metadata only; there is no file upload or object storage.
- Notifications are in-app only. A partner portal explicitly requests one after saving a tracking event.
- A local customer-to-delivery workflow was manually verified, but no browser end-to-end automation suite or production environment is provided.
- Build success alone does not prove MySQL connectivity, Flyway startup, Compose health, or multi-service behavior; the verification record above describes the local runtime checks actually performed.
- Production still needs operational role provisioning, external secret management, rate limiting, structured observability, backup/restore drills and production-grade browser/session protections.
