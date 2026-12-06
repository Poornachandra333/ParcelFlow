# ParcelFlow Dispatch Service

Dispatch Service manages partner verification, shipment assignment, and preserved assignment-attempt history in its own MySQL 8 database, `dispatch_db`. It runs on Java 21 / Spring Boot 3.5 at port `8084`.

## Prerequisites

- Java 21
- Maven 3.9+
- MySQL 8
- Identity and Shipment Service URLs for partner registration and shipment assignment
- The same HS256 signing secret and issuer as Identity Service

## Create the database

Connect to local MySQL 8 as an administrator. Preserve existing databases and replace the password placeholders locally:

```sql
CREATE DATABASE IF NOT EXISTS dispatch_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'dispatch_app'@'127.0.0.1' IDENTIFIED BY '<set-a-strong-password-locally>';
CREATE USER IF NOT EXISTS 'dispatch_app'@'localhost' IDENTIFIED BY '<set-a-strong-password-locally>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON dispatch_db.* TO 'dispatch_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON dispatch_db.* TO 'dispatch_app'@'localhost';
```

Use the same locally chosen password for the two host entries. The app account needs schema privileges for Flyway in this demo. Production should use a separate migration identity and a more restrictive runtime grant.

## Build and run

From the repository root:

```powershell
mvn '-Dmaven.test.skip=true' -f services/dispatch-service/pom.xml clean package
```

Configure database credentials, the shared JWT settings, and service URLs in the current PowerShell process. Do not put credentials in source files or `.env` files. HTTP downstream URLs are accepted only for loopback development addresses (`localhost`, `127.0.0.1`, or `::1`); remote downstream URLs must use HTTPS because Dispatch forwards the caller's bearer token.

```powershell
$env:DISPATCH_DB_URL = 'jdbc:mysql://localhost:3306/dispatch_db'
$env:DISPATCH_DB_USERNAME = 'dispatch_app'
$secureDbPassword = Read-Host 'Dispatch MySQL password' -AsSecureString
$env:DISPATCH_DB_PASSWORD = (New-Object System.Net.NetworkCredential('', $secureDbPassword)).Password

$secureJwtSecret = Read-Host 'Identity JWT signing secret' -AsSecureString
$env:IDENTITY_JWT_SECRET = (New-Object System.Net.NetworkCredential('', $secureJwtSecret)).Password
$env:IDENTITY_JWT_ISSUER = 'parcelflow-identity'
$env:IDENTITY_SERVICE_URL = 'http://localhost:8081'
$env:SHIPMENT_SERVICE_URL = 'http://localhost:8082'

java -jar services/dispatch-service/target/dispatch-service-0.1.0-SNAPSHOT.jar
```

Flyway applies `V1__create_dispatch_tables.sql`; Hibernate validates the schema. Dispatch validates JWT signature, issuer, and time claims. It uses the incoming ADMIN token for REST calls to Identity and Shipment and does not log the token. Connection and read timeouts default to two and three seconds.

## Environment variables

| Variable | Required | Default / purpose |
| --- | --- | --- |
| `DISPATCH_DB_URL` | No | `jdbc:mysql://localhost:3306/dispatch_db` |
| `DISPATCH_DB_USERNAME` | Yes | Dispatch-owned MySQL account |
| `DISPATCH_DB_PASSWORD` | Yes | Dispatch-owned MySQL password |
| `IDENTITY_JWT_SECRET` | Yes | Shared HS256 secret, at least 32 UTF-8 bytes |
| `IDENTITY_JWT_ISSUER` | No | `parcelflow-identity` |
| `IDENTITY_SERVICE_URL` | No | `http://localhost:8081` |
| `SHIPMENT_SERVICE_URL` | No | `http://localhost:8082` |
| `SERVICE_CLIENT_CONNECT_TIMEOUT` | No | `2s` |
| `SERVICE_CLIENT_READ_TIMEOUT` | No | `3s` |

Remote service URLs must use HTTPS. URL user-info, query strings, and fragments are rejected at startup.

The identity accounts must already exist and have the correct role. Dispatch does not change Identity roles or accept user-supplied identity documents. Administrative partner registration first confirms the Identity account has `DELIVERY_PARTNER`; the local profile begins in `PENDING` until an administrator verifies it. Public customer registration cannot create partner accounts.

## Dispatch states and transitions

- `UNASSIGNED` → `ASSIGNED`: administrator assigns a verified, active partner.
- `ASSIGNED` → `ACCEPTED`: the currently assigned partner accepts.
- `ASSIGNED` → `REASSIGNMENT_REQUIRED`: the assigned partner rejects with a reason.
- `ASSIGNED`, `ACCEPTED`, or `REASSIGNMENT_REQUIRED` → `ASSIGNED`: administrator reassigns with a required reason.
- Any non-cancelled state → `CANCELLED`: administrator cancels with a required reason; cancellation is terminal.

Every assignment attempt remains in `dispatch_assignments`; old assignments are marked `REJECTED`, `SUPERSEDED`, or `CANCELLED` rather than deleted. A unique constraint prevents more than one dispatch record per shipment, and optimistic locking protects concurrent state updates.

## API

All administrative routes require an ADMIN bearer token; partner routes require DELIVERY_PARTNER. Partner identity is always derived from the signed numeric `uid` claim. No cross-database queries or foreign keys are used.

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/admin/partners` | Register `{ "identityUserId": 123 }`; creates a PENDING profile after Identity role verification |
| `GET` | `/api/admin/partners` | List partner profiles and verification state |
| `POST` | `/api/admin/partners/{userId}/verify` | Verify a pending/rejected profile |
| `POST` | `/api/admin/partners/{userId}/reject` | Reject with `{ "reason": "..." }` |
| `POST` | `/api/admin/partners/{userId}/activate` | Activate a profile |
| `POST` | `/api/admin/partners/{userId}/deactivate` | Deactivate a profile |
| `POST` | `/api/admin/dispatch/{shipmentId}/assign` | Assign `{ "partnerUserId": 123 }` |
| `POST` | `/api/admin/dispatch/{shipmentId}/reassign` | Reassign with `partnerUserId` and a required `reason` |
| `POST` | `/api/admin/dispatch/{shipmentId}/cancel` | Cancel with a required `reason` |
| `GET` | `/api/admin/dispatch` | List dispatch records |
| `GET` | `/api/admin/dispatch/{shipmentId}` | Get a dispatch record |
| `GET` | `/api/admin/dispatch/{shipmentId}/history` | View assignment attempts |
| `GET` | `/api/partner/assignments` | List the authenticated partner's current assignments |
| `GET` | `/api/partner/assignments/{id}` | View an assignment owned by the authenticated partner |
| `POST` | `/api/partner/assignments/{id}/accept` | Accept a current assignment |
| `POST` | `/api/partner/assignments/{id}/reject` | Reject a current assignment with a reason |
| `GET` | `/actuator/health` | Public health endpoint |

Shipment existence is checked through `GET /api/admin/shipments/{id}`. Partner role is checked through `GET /api/admin/users/{id}`. A missing downstream resource maps to 404 and unavailable dependencies map to 503 without exposing downstream response bodies.

## Container image

Build from this directory after packaging:

```powershell
docker build -t parcelflow/dispatch-service:local .
```

The image uses a non-root JRE runtime. Set database, JWT, and service URL variables at runtime. The MySQL server remains externally managed.

## Limitations

- Partner role assignment in Identity remains a trusted operational process; this service only registers and verifies an already role-authorized Identity account.
- Identity and Shipment REST calls are synchronous and have no retry or circuit-breaker policy.
- Dispatch state is separate from Shipment booking status; tracking events and delivery completion are not implemented.
