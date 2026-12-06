# ParcelFlow Identity Service

The Identity Service is an independently runnable Java 21 / Spring Boot 3.5 service. It owns customer identity data in the dedicated MySQL 8 database `identity_db`. Schema changes are managed by Flyway.

## Prerequisites

- Java 21
- Maven 3.9+
- MySQL 8

## Create the database

Connect to MySQL 8 with an administrator account and run, changing only the placeholder password locally:

```sql
CREATE DATABASE IF NOT EXISTS identity_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

CREATE USER 'identity_app'@'127.0.0.1' IDENTIFIED BY '<choose-a-strong-password-locally>';
CREATE USER 'identity_app'@'localhost' IDENTIFIED BY '<choose-a-strong-password-locally>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON identity_db.* TO 'identity_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON identity_db.* TO 'identity_app'@'localhost';
```

Replace both password placeholders with the same locally chosen value. Do not commit credentials. The application account needs schema privileges so Flyway can apply migrations. Existing databases should be preserved; use `CREATE DATABASE IF NOT EXISTS` when setting up a database that may already exist.

## Configure and run

Set configuration in the process environment. Do not put credentials in committed files. The JWT secret must be at least 32 UTF-8 bytes. Shipment Service must use the exact same secret and issuer as Identity Service to validate access tokens.

Example PowerShell setup for the current terminal:

```powershell
$env:IDENTITY_DB_URL = 'jdbc:mysql://localhost:3306/identity_db'
$env:IDENTITY_DB_USERNAME = 'identity_app'
$securePassword = Read-Host 'MySQL password' -AsSecureString
$env:IDENTITY_DB_PASSWORD = (New-Object System.Net.NetworkCredential('', $securePassword)).Password

$randomBytes = New-Object byte[] 32
$random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$random.GetBytes($randomBytes)
$env:IDENTITY_JWT_SECRET = [Convert]::ToBase64String($randomBytes)
$random.Dispose()
```

From this directory, build the executable JAR without compiling or running tests:

```powershell
mvn '-Dmaven.test.skip=true' package
```

Run the service:

```powershell
java -jar target/identity-service-0.1.0-SNAPSHOT.jar
```

Spring Boot starts Flyway migrations automatically and validates the resulting schema with Hibernate. The application exits with a configuration or database connection error if required settings or MySQL are unavailable.

## Container image

Build the JAR first using the Maven command above, then build the runtime image from this directory:

```powershell
docker build -t parcelflow/identity-service:local .
```

The image runs as a non-root user and expects the database and JWT settings to be supplied at container runtime. Connect it to an existing MySQL 8 instance; no database container or Compose stack is included.

## Environment variables

| Variable | Required | Default / purpose |
| --- | --- | --- |
| `IDENTITY_DB_URL` | No | `jdbc:mysql://localhost:3306/identity_db` |
| `IDENTITY_DB_USERNAME` | Yes | MySQL application user |
| `IDENTITY_DB_PASSWORD` | Yes | MySQL application password |
| `IDENTITY_JWT_SECRET` | Yes | HMAC signing secret, at least 32 UTF-8 bytes |
| `IDENTITY_JWT_ISSUER` | No | `parcelflow-identity` |
| `IDENTITY_JWT_ACCESS_TOKEN_TTL` | No | `15m` |

No `.env` file is required; environment variables are read directly by Spring Boot.

## API

All request and response bodies use JSON. Validation and application errors use `application/problem+json`.

### `POST /api/auth/register`

Public customer registration. The role is always assigned as `CUSTOMER`; this endpoint does not accept a role field.

```json
{
  "fullName": "Example Customer",
  "email": "customer@example.com",
  "password": "<use-a-unique-password-of-at-least-12-characters>"
}
```

Returns `201 Created` with the profile. A previously registered email returns `409 Conflict`.

### `POST /api/auth/login`

Accepts `email` and `password`, and returns a signed HS256 bearer access token. Invalid credentials return `401 Unauthorized` with a generic message.

### `GET /api/auth/me`

Requires `Authorization: Bearer <access-token>`. Returns the authenticated user's profile without password data.

### `GET /api/admin/users/{id}`

Requires an `ADMIN` bearer token. Returns only the Identity user ID, full name, and role. Dispatch uses this endpoint to verify that an onboarding account already has the `DELIVERY_PARTNER` role; it does not expose email or password data. This lookup does not provision roles or replace the trusted operational process for creating administrator and delivery-partner identities.

### `GET /actuator/health`

Unauthenticated health endpoint. Actuator does not expose health details publicly.

## Roles and authorization

The service recognizes `CUSTOMER`, `ADMIN`, and `DELIVERY_PARTNER`. Public self-registration creates customer accounts only; administrator and delivery partner accounts must be provisioned through a trusted operational process. JWT role claims are mapped to Spring Security authorities. `/api/admin/**`, `/api/delivery-partner/**`, and `/api/customer/**` are protected by their corresponding roles; other routes require authentication unless explicitly public.
