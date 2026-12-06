# ParcelFlow Shipment Service

The Shipment Service independently owns shipment bookings in the MySQL 8 database `shipment_db`. It runs on Java 21 and Spring Boot 3.5 at port `8082`. Flyway applies schema changes, and Hibernate validates the migrated schema at startup.

## Prerequisites

- Java 21
- Maven 3.9+
- MySQL 8
- The Identity Service signing secret and issuer used for JWT validation

## Create the database

Connect to MySQL with an administrator account and run:

```sql
CREATE DATABASE shipment_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

CREATE USER 'shipment_app'@'127.0.0.1' IDENTIFIED BY '<choose-a-strong-password-locally>';
CREATE USER 'shipment_app'@'localhost' IDENTIFIED BY '<choose-a-strong-password-locally>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON shipment_db.* TO 'shipment_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON shipment_db.* TO 'shipment_app'@'localhost';
```

Replace the placeholder password locally. Do not commit credentials. The application account requires schema privileges so Flyway can create and update the service-owned schema.

## Configure and run

Set the database credentials and the same JWT secret and issuer used by Identity Service in the current terminal environment. Do not store secrets in source files or commit them.

```powershell
$env:SHIPMENT_DB_URL = 'jdbc:mysql://localhost:3306/shipment_db'
$env:SHIPMENT_DB_USERNAME = 'shipment_app'
$securePassword = Read-Host 'MySQL password' -AsSecureString
$env:SHIPMENT_DB_PASSWORD = (New-Object System.Net.NetworkCredential('', $securePassword)).Password

$secureJwtSecret = Read-Host 'Identity JWT signing secret' -AsSecureString
$env:IDENTITY_JWT_SECRET = (New-Object System.Net.NetworkCredential('', $secureJwtSecret)).Password
$env:IDENTITY_JWT_ISSUER = 'parcelflow-identity'
```

The JWT secret must be identical to Identity Service's `IDENTITY_JWT_SECRET` value and at least 32 UTF-8 bytes. When the issuer variable is unset, the service uses `parcelflow-identity`.

From this directory, build the executable JAR without running tests:

```powershell
mvn '-Dmaven.test.skip=true' package
```

Run the service:

```powershell
java -jar target/shipment-service-0.1.0-SNAPSHOT.jar
```

On startup, Flyway migrates `shipment_db` and Hibernate validates the resulting schema. Startup fails if required database credentials or the JWT secret are missing.

## Container image

Build the JAR first using the Maven command above, then build the runtime image from this directory:

```powershell
docker build -t parcelflow/shipment-service:local .
```

The image runs as a non-root user and expects database and JWT environment variables at container runtime. Use an existing MySQL 8 instance; no database container or Compose stack is included.

## Environment variables

| Variable | Required | Default / purpose |
| --- | --- | --- |
| `SHIPMENT_DB_URL` | No | `jdbc:mysql://localhost:3306/shipment_db` |
| `SHIPMENT_DB_USERNAME` | Yes | MySQL application user |
| `SHIPMENT_DB_PASSWORD` | Yes | MySQL application password |
| `IDENTITY_JWT_SECRET` | Yes | Exact HS256 signing secret configured in Identity Service; at least 32 UTF-8 bytes |
| `IDENTITY_JWT_ISSUER` | No | `parcelflow-identity`; must match the Identity Service issuer |

## API

All request and response bodies use JSON. Validation and application errors use `application/problem+json`.

### `POST /api/shipments`

Requires a `CUSTOMER` bearer token. The request accepts recipient full name, recipient phone number, pickup address, delivery address, package description, and package weight in kilograms. Customer ID and role are taken from the verified JWT, never from request data. Returns `201 Created` with the shipment.

### `GET /api/shipments` and `GET /api/shipments/{id}`

Require a `CUSTOMER` bearer token and return only shipments owned by that token's user ID. A shipment not found or not owned by the caller returns `404 Not Found`.

### `GET /api/admin/shipments` and `GET /api/admin/shipments/{id}`

Require an `ADMIN` bearer token.

### `GET /actuator/health`

Public health endpoint; health details are not exposed.

The service validates HS256 signatures, the configured issuer, and JWT time claims. It consumes Identity Service's `uid` numeric claim and `roles` string-array claim. It does not connect to `identity_db`.
