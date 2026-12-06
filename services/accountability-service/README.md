# Accountability Service

The Accountability Service owns delivery verification codes, proof metadata, customer disputes, and related audit records. Data is stored only in MySQL 8 `accountability_db`.

## Requirements and local configuration

Java 21, Maven 3.9+, and MySQL 8. The service defaults to port `8086`.

| Environment variable | Purpose |
| --- | --- |
| `ACCOUNTABILITY_DB_URL` | JDBC URL for `accountability_db` |
| `ACCOUNTABILITY_DB_USERNAME` / `ACCOUNTABILITY_DB_PASSWORD` | Account limited to this schema; Flyway needs schema privileges |
| `IDENTITY_JWT_SECRET` | Shared HS256 secret used by Identity |
| `IDENTITY_JWT_ISSUER` | Defaults to `parcelflow-identity` |
| `SHIPMENT_SERVICE_URL` | Defaults to `http://localhost:8082` |
| `DISPATCH_SERVICE_URL` | Defaults to `http://localhost:8084` |
| `SERVICE_CONNECT_TIMEOUT` / `SERVICE_READ_TIMEOUT` | REST client bounds |
| `PARCELFLOW_ALLOW_INTERNAL_HTTP` | Defaults to false; only enable on an isolated internal network |

Create `accountability_db` and `accountability_app` in MySQL 8. Keep database credentials and the JWT secret outside source control.

## API

All endpoints require a valid Identity JWT except health.

| Method | Path | Access |
| --- | --- | --- |
| `POST` | `/api/accountability/shipments/{shipmentId}/delivery-otp` | Shipment-owning CUSTOMER |
| `POST` | `/api/accountability/shipments/{shipmentId}/delivery-otp/verify` | Assigned DELIVERY_PARTNER |
| `GET` | `/api/accountability/shipments/{shipmentId}/delivery-otp/verified` | Assigned DELIVERY_PARTNER |
| `POST` | `/api/accountability/shipments/{shipmentId}/proof` | Assigned DELIVERY_PARTNER |
| `POST` | `/api/accountability/shipments/{shipmentId}/disputes` | Shipment-owning CUSTOMER |
| `GET` | `/api/accountability/shipments/{shipmentId}/disputes` | Shipment-owning CUSTOMER |
| `GET` | `/api/accountability/disputes/mine` | CUSTOMER |
| `GET` | `/api/accountability/disputes` | ADMIN |
| `PATCH` | `/api/accountability/disputes/{disputeId}` | ADMIN |
| `GET` | `/actuator/health` | Public |

Codes are stored as BCrypt hashes, expire after a short validity window, and have a limited number of verification attempts. A code is returned to the authenticated customer API caller because no SMS/email provider is implemented. Proof captures metadata only; it does not upload files or images. Disputes are paginated.

## Build and run

```powershell
mvn -DskipTests package
java -jar target/accountability-service-0.1.0-SNAPSHOT.jar
```

Startup applies Flyway migrations and validates Hibernate mappings. The service calls Shipment and Dispatch over bounded REST requests; it does not access their databases.
