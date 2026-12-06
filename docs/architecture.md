# ParcelFlow Architecture

## Product scope

ParcelFlow is a distributed logistics platform delivered as independently runnable Spring Boot services. Identity, shipment booking, configurable pricing quotes, and dispatch assignment are implemented. Tracking history, accountability/audit, notifications, the API Gateway, and portals remain planned.

## Implemented service boundaries

### Identity Service

- Owns customer accounts, BCrypt password hashes, login, and JWT issuance.
- Uses Spring Boot 3.5 / Java 21 and listens on port `8081`.
- Persists only in MySQL 8 `identity_db`; migrations are under `services/identity-service/src/main/resources/db/migration`.
- Public registration assigns the `CUSTOMER` role. Administrative and delivery-partner account provisioning is not exposed as a public API.
- Exposes `GET /api/admin/users/{id}` to ADMIN callers as a minimal role/name lookup used by Dispatch partner onboarding. It returns no credentials or password data.

### Shipment Service

- Owns shipment creation and customer/admin shipment queries.
- Uses Spring Boot 3.5 / Java 21 and listens on port `8082`.
- Persists only in MySQL 8 `shipment_db`; migrations are under `services/shipment-service/src/main/resources/db/migration`.
- Derives `customer_id` from the signed JWT `uid` claim and scopes customer reads by both shipment ID and customer ID.
- Admin shipment routes require the JWT `ADMIN` role.
- Shipment records begin at `CREATED`; generated tracking numbers are identifiers only, not a tracking-history implementation.

### Pricing Service

- Calculates stateless quotes using configurable base, per-kilogram, delivery-zone, and delivery-speed charges.
- Uses configured delivery-zone bands rather than claiming real geographic distance.
- Requires a CUSTOMER JWT for `POST /api/pricing/quote`; exposes only the Actuator health endpoint publicly.
- Does not persist quote results or own a database. This avoids unnecessary storage for reproducible calculations from current configuration.

### Dispatch Service

- Owns delivery-partner profiles, dispatch state, and preserved assignment-attempt history in MySQL 8 `dispatch_db`.
- Uses port `8084`; Flyway migrations are under `services/dispatch-service/src/main/resources/db/migration`.
- Requires ADMIN for partner administration and dispatch management; DELIVERY_PARTNER for their own assignments and responses.
- Verifies that an onboarding identity has the `DELIVERY_PARTNER` role through Identity's admin lookup API. An admin then verifies or rejects the Dispatch-owned profile. Identity role provisioning remains a trusted operational process; public customer registration cannot create partner roles.
- Before assignment, checks shipment existence through Shipment's ADMIN endpoint. It forwards the caller's validated bearer token with bounded connection/read timeouts and never queries Shipment or Identity databases directly.
- Assignment state transitions are enforced in the service layer, with optimistic locking and a unique dispatch record per shipment.

### Planned components

Tracking history, accountability/audit, notifications, an API gateway, and customer/admin/delivery-partner frontends are not implemented. Kafka and Redis are future integration options, not current dependencies.

## Authentication contract

Identity signs JWTs using HS256 and the UTF-8 bytes of `IDENTITY_JWT_SECRET`. The secret must be at least 32 bytes. Identity sets issuer `parcelflow-identity` by default, subject to the account email, numeric `uid`, `name`, `roles` as a string array, `iat`, and `exp`.

Shipment, Pricing, and Dispatch use the same secret and issuer configuration, validate HS256 signatures and standard issuer/time claims, and map the known roles `CUSTOMER`, `ADMIN`, and `DELIVERY_PARTNER` to Spring Security authorities. All processes must receive exactly the same environment secret and issuer. Services trust identity claims only after signature validation; customer and partner IDs are derived from the signed numeric `uid`.

## Data ownership

Each stateful service has an independent database, migration history, and application account. Identity owns `identity_db`; Shipment owns `shipment_db`; Dispatch owns `dispatch_db`. Pricing is stateless and has no database. Shipment and Dispatch store external identity/shipment IDs as identifiers only. Direct cross-service table access and cross-database foreign keys are prohibited.

Synchronous communication uses explicit REST contracts and configurable URLs. Dispatch calls Identity for a safe admin-only identity role lookup and Shipment for shipment existence. Client connect/read timeouts are configurable. There are no retries, service registry, shared transactions, or Kafka dependency.

## Technology

- Java 21, Spring Boot 3.5, Maven
- Spring Web, Spring Security OAuth2 Resource Server, Spring Data JPA / Hibernate
- MySQL 8, MySQL Connector/J, Flyway
- Spring Boot Actuator health endpoints
- BCrypt and HS256 JWTs

## Local ports and health

| Service | Port | Health endpoint |
| --- | ---: | --- |
| Identity Service | 8081 | `/actuator/health` |
| Shipment Service | 8082 | `/actuator/health` |
| Pricing Service | 8083 | `/actuator/health` |
| Dispatch Service | 8084 | `/actuator/health` |

Port 8081 is used by Identity because port 8080 may be occupied by Oracle TNS Listener on the development machine. Service ports and credentials are configured separately.

## Security and operations

- API authorization is stateless and role-based; no permissive CORS configuration is currently enabled.
- Credentials and signing secrets are supplied through process environment variables and must not be committed.
- Actuator exposes only health and hides health details from unauthenticated callers.
- Runtime database behavior requires local MySQL 8 and credentials; Maven packaging alone does not prove migrations or connectivity.
- Runtime app users currently require schema privileges for Flyway. Production should use a separate migration identity and a more restrictive runtime grant.
- Dispatch calls to Identity and Shipment use the same incoming ADMIN bearer token and do not log it. Integration base URLs and timeouts are environment-configurable; non-loopback URLs must use HTTPS.
- The API Gateway remains a placeholder. Services can be called independently; a Gateway should be added when edge routing and deployment topology are defined.

## Repository layout

```text
services/
  identity-service/    # Implemented
  shipment-service/    # Implemented
  pricing-service/     # Implemented, stateless quote calculation
  dispatch-service/    # Implemented, verified partner dispatch
  api-gateway/         # Planned
  tracking-service/    # Planned
  notification-service/# Planned
frontend/
  customer-portal/     # Planned
  admin-portal/        # Planned
  delivery-partner-portal/ # Planned
docs/
```

Services build and run independently. There is no Compose environment because the local MySQL instance and its credential bootstrap are managed outside the application containers.
