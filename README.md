# ParcelFlow

ParcelFlow is a distributed logistics and shipment-booking platform. Customers can register and authenticate, request transparent shipment quotes, book shipments, and retrieve only their own bookings. Administrators can review shipments, onboard verified delivery-partner profiles, and manage auditable dispatch assignments.

## Current implementation

| Component | Status | Local port | Data store |
| --- | --- | ---: | --- |
| Identity Service | Implemented | 8081 | MySQL 8 `identity_db` |
| Shipment Service | Implemented | 8082 | MySQL 8 `shipment_db` |
| Pricing Service | Implemented | 8083 | Configuration only; quotes are not persisted |
| Dispatch Service | Implemented | 8084 | MySQL 8 `dispatch_db` |
| Tracking history, accountability/audit, notifications, API gateway | Planned | — | — |
| JavaScript/React customer, admin, delivery partner web applications | Planned | — | — |

The implemented services are separate Spring Boot applications with independent Maven builds and service-owned databases where persistence is needed. The Gateway directory remains a placeholder. No web applications, Kafka, or Redis have been implemented.

## Customer workflow today

1. Register a customer account and log in through Identity Service.
2. Receive an HS256 access token containing the account ID (`uid`), role array (`roles`), issuer, subject, and expiration.
3. Request an indicative price quote from Pricing Service using package weight, a configured delivery zone, and delivery speed.
4. Submit shipment recipient, address, package, and weight details to Shipment Service.
5. Receive a generated tracking number and `CREATED` booking status, then list or retrieve only owned shipments.

Administrators can list and retrieve shipments, register an existing `DELIVERY_PARTNER` identity in Dispatch, review/verify the partner profile, assign shipments, and inspect assignment history. Delivery partners can see only their own assignments and accept or reject a current assignment. Public registration always assigns `CUSTOMER`; administrative and delivery-partner identities require a trusted provisioning process.

## Technology

- Java 21, Spring Boot 3.5, Maven
- Spring Web, Spring Security OAuth2 Resource Server, Spring Data JPA / Hibernate
- MySQL 8 only, with Flyway migrations and one database per service
- Spring Boot Actuator health endpoints
- BCrypt password hashing and HS256 JWTs
- Dispatch uses bounded REST calls to Identity and Shipment; no shared tables, service registry, or Kafka dependency

## APIs

### Identity Service (`http://localhost:8081`)

| Method | Path | Access |
| --- | --- | --- |
| `POST` | `/api/auth/register` | Public; creates a CUSTOMER |
| `POST` | `/api/auth/login` | Public |
| `GET` | `/api/auth/me` | Authenticated |
| `GET` | `/api/admin/users/{id}` | ADMIN; minimal identity role lookup for Dispatch |
| `GET` | `/actuator/health` | Public |

### Shipment Service (`http://localhost:8082`)

| Method | Path | Access |
| --- | --- | --- |
| `POST` | `/api/shipments` | CUSTOMER |
| `GET` | `/api/shipments` | CUSTOMER; own records only |
| `GET` | `/api/shipments/{id}` | CUSTOMER; own record only |
| `GET` | `/api/admin/shipments` | ADMIN |
| `GET` | `/api/admin/shipments/{id}` | ADMIN |
| `GET` | `/actuator/health` | Public |

Shipment creation accepts `recipientFullName`, `recipientPhoneNumber`, `pickupAddress`, `deliveryAddress`, `packageDescription`, and `packageWeightKg`. Ownership is taken from the verified JWT, never from request data.

### Pricing Service (`http://localhost:8083`)

| Method | Path | Access |
| --- | --- | --- |
| `POST` | `/api/pricing/quote` | CUSTOMER |
| `GET` | `/actuator/health` | Public |

Quotes show base, weight, zone, and delivery-speed charges. Initial INR pricing values are environment-configurable. The service uses zone bands, not real map distance, and does not persist quotes or require a database.

### Dispatch Service (`http://localhost:8084`)

| Method | Path | Access |
| --- | --- | --- |
| `POST` | `/api/admin/partners` | ADMIN; register a DELIVERY_PARTNER identity as PENDING |
| `GET` | `/api/admin/partners` | ADMIN |
| `POST` | `/api/admin/partners/{userId}/verify` | ADMIN |
| `POST` | `/api/admin/partners/{userId}/reject` | ADMIN |
| `POST` | `/api/admin/partners/{userId}/activate` / `/deactivate` | ADMIN |
| `POST` | `/api/admin/dispatch/{shipmentId}/assign` | ADMIN |
| `POST` | `/api/admin/dispatch/{shipmentId}/reassign` | ADMIN; reason required |
| `POST` | `/api/admin/dispatch/{shipmentId}/cancel` | ADMIN; reason required |
| `GET` | `/api/admin/dispatch` and `/api/admin/dispatch/{shipmentId}` | ADMIN |
| `GET` | `/api/admin/dispatch/{shipmentId}/history` | ADMIN |
| `GET` | `/api/partner/assignments` and `/api/partner/assignments/{id}` | DELIVERY_PARTNER; own assignments only |
| `POST` | `/api/partner/assignments/{id}/accept` / `/reject` | DELIVERY_PARTNER; reject requires a reason |
| `GET` | `/actuator/health` | Public |

Dispatch verifies partner role through Identity and shipment existence through Shipment's admin API. It forwards the validated admin bearer token and stores only opaque user/shipment IDs in its own database.

## Local prerequisites

- Java 21
- Maven 3.9+
- MySQL 8
- Windows PowerShell examples below; no `.env` file is required.

Create `identity_db` / `identity_app`, `shipment_db` / `shipment_app`, and `dispatch_db` / `dispatch_app` in local MySQL using the service-specific guides. The Pricing Service is stateless and has no database. Preserve existing databases and never use production credentials for local development.

For each application user, grant privileges only on its own database. The user needs the schema privileges listed in that service's README so Flyway can apply migrations.

## Build

From the repository root:

```powershell
mvn '-Dmaven.test.skip=true' -f services/identity-service/pom.xml clean package
mvn '-Dmaven.test.skip=true' -f services/shipment-service/pom.xml clean package
mvn '-Dmaven.test.skip=true' -f services/pricing-service/pom.xml clean package
mvn '-Dmaven.test.skip=true' -f services/dispatch-service/pom.xml clean package
```

Tests are intentionally skipped; this repository does not include JUnit, Mockito, or Testcontainers.

## Configure and run locally

Use the same JWT secret and issuer in both services. Keep the secret in process environment only; do not save it in source, shell transcripts, or `.env` files.

In a PowerShell session, enter the database passwords using secure prompts and generate one shared local signing secret:

```powershell
$secureIdentityPassword = Read-Host 'Identity MySQL password' -AsSecureString
$env:IDENTITY_DB_USERNAME = 'identity_app'
$env:IDENTITY_DB_PASSWORD = (New-Object System.Net.NetworkCredential('', $secureIdentityPassword)).Password
$env:IDENTITY_DB_URL = 'jdbc:mysql://127.0.0.1:3306/identity_db'

$secureShipmentPassword = Read-Host 'Shipment MySQL password' -AsSecureString
$env:SHIPMENT_DB_USERNAME = 'shipment_app'
$env:SHIPMENT_DB_PASSWORD = (New-Object System.Net.NetworkCredential('', $secureShipmentPassword)).Password
$env:SHIPMENT_DB_URL = 'jdbc:mysql://127.0.0.1:3306/shipment_db'

$secureDispatchPassword = Read-Host 'Dispatch MySQL password' -AsSecureString
$env:DISPATCH_DB_USERNAME = 'dispatch_app'
$env:DISPATCH_DB_PASSWORD = (New-Object System.Net.NetworkCredential('', $secureDispatchPassword)).Password
$env:DISPATCH_DB_URL = 'jdbc:mysql://127.0.0.1:3306/dispatch_db'

$randomBytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($randomBytes)
$env:IDENTITY_JWT_SECRET = [Convert]::ToBase64String($randomBytes)
[Array]::Clear($randomBytes, 0, $randomBytes.Length)
$rng.Dispose()
$env:IDENTITY_JWT_ISSUER = 'parcelflow-identity'
```

Start each JAR in a child process from that same PowerShell session so they inherit identical environment values:

```powershell
Start-Process java -ArgumentList '-jar', 'C:\Projects\ParcelFlow\services\identity-service\target\identity-service-0.1.0-SNAPSHOT.jar' -WorkingDirectory 'C:\Projects\ParcelFlow\services\identity-service'
Start-Process java -ArgumentList '-jar', 'C:\Projects\ParcelFlow\services\shipment-service\target\shipment-service-0.1.0-SNAPSHOT.jar' -WorkingDirectory 'C:\Projects\ParcelFlow\services\shipment-service'
Start-Process java -ArgumentList '-jar', 'C:\Projects\ParcelFlow\services\pricing-service\target\pricing-service-0.1.0-SNAPSHOT.jar' -WorkingDirectory 'C:\Projects\ParcelFlow\services\pricing-service'
Start-Process java -ArgumentList '-jar', 'C:\Projects\ParcelFlow\services\dispatch-service\target\dispatch-service-0.1.0-SNAPSHOT.jar' -WorkingDirectory 'C:\Projects\ParcelFlow\services\dispatch-service'
```

Verify health:

```powershell
Invoke-RestMethod http://localhost:8081/actuator/health
Invoke-RestMethod http://localhost:8082/actuator/health
Invoke-RestMethod http://localhost:8083/actuator/health
Invoke-RestMethod http://localhost:8084/actuator/health
```

The first startup runs each service's Flyway migration and validates its schema with Hibernate. Each service fails startup if required database credentials or the signing secret are absent. Closing the PowerShell session does not stop child services on Windows, but the environment variables are not persisted for later restarts; regenerate a shared secret and reconfigure both services together when restarting.

## Container images

Each implemented service has a runtime-only, non-root Dockerfile. Pricing requires only its JWT and pricing environment variables; the other services expect an externally managed MySQL 8 instance. There is intentionally no Compose stack: database credentials, existing MySQL ownership, and shared-secret initialization must be configured explicitly rather than embedded in a local stack.

## Known limitations and next work

- Shipment listing is currently unpaginated; add bounded pagination before large-scale use.
- No CORS policy is configured. A browser frontend on another origin will need a narrowly allowlisted policy.
- Local application-user database grants include Flyway schema privileges. Production deployments should separate migration and runtime credentials.
- There is no automated test suite yet. Source compilation and packaging do not verify database migrations or service-to-service runtime behavior.
- Pricing uses illustrative zone-based values, not a live carrier tariff or geospatial distance service.
- Dispatch onboarding requires an existing Identity account with the `DELIVERY_PARTNER` role; public self-registration cannot grant that role.
- Tracking history, notifications, accountability/audit, API gateway, frontend applications, deployment orchestration, Kafka, and Redis remain planned.

## Suggested next phases

1. Add focused automated verification for APIs, authorization, state transitions, and database migrations without committing credentials.
2. Run an end-to-end local flow with MySQL and real Identity/Shipment service tokens.
3. Add tracking events and operational accountability/audit with clear ownership and retention.
4. Build a JavaScript/React customer experience; configure narrowly scoped CORS for its development origin.
5. Add notifications and an API gateway when deployment needs justify them; evaluate Kafka and Redis as explicit requirements emerge.

See [architecture](docs/architecture.md), [workflows](docs/workflows.md), the [Identity Service guide](services/identity-service/README.md), [Shipment Service guide](services/shipment-service/README.md), [Pricing Service guide](services/pricing-service/README.md), and [Dispatch Service guide](services/dispatch-service/README.md).
