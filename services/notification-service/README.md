# Notification Service

The Notification Service provides a per-user in-app inbox in its own MySQL 8 database. It does not send email or SMS.

## Requirements and local configuration

Java 21, Maven 3.9+, and MySQL 8. The service defaults to port `8087`.

| Environment variable | Purpose |
| --- | --- |
| `NOTIFICATION_DB_URL` | JDBC URL for `notification_db` |
| `NOTIFICATION_DB_USERNAME` / `NOTIFICATION_DB_PASSWORD` | Account limited to this schema; Flyway needs schema privileges |
| `IDENTITY_JWT_SECRET` | Shared HS256 secret used by Identity |
| `IDENTITY_JWT_ISSUER` | Defaults to `parcelflow-identity` |
| `IDENTITY_SERVICE_URL` | Defaults to `http://localhost:8081` |
| `DISPATCH_SERVICE_URL` | Defaults to `http://localhost:8084` |
| `TRACKING_SERVICE_URL` | Defaults to `http://localhost:8085` |
| `SERVICE_CONNECT_TIMEOUT` / `SERVICE_READ_TIMEOUT` | REST client bounds |
| `PARCELFLOW_ALLOW_INTERNAL_HTTP` | Defaults to false; only enable on an isolated internal network |

Create `notification_db` and `notification_app` in MySQL 8.

## API

All endpoints require a valid Identity JWT except health. Inbox operations are scoped to the current user; administrative operations require ADMIN.

| Method | Path | Access |
| --- | --- | --- |
| `GET` | `/api/notifications` | Authenticated user; own paginated inbox |
| `POST` | `/api/notifications` | Authenticated user; self-notification |
| `POST` | `/api/notifications/shipment-updates` | DELIVERY_PARTNER; validates latest tracking event and active assignment |
| `PATCH` | `/api/notifications/{id}/read` | Notification recipient |
| `GET` | `/api/admin/notifications` | ADMIN; paginated inbox |
| `POST` | `/api/admin/notifications` | ADMIN; validates the recipient through Identity |
| `PATCH` | `/api/admin/notifications/{id}/read` | ADMIN |
| `GET` | `/actuator/health` | Public |

Shipment update messages use the recipient ID from Dispatch's assignment snapshot and an event ID from Tracking. A database uniqueness constraint prevents duplicate notification records for a recipient/event pair. The portal requests a notification after it records a partner status event; there is no message broker or automatic retry.

## Build and run

```powershell
mvn -DskipTests package
java -jar target/notification-service-0.1.0-SNAPSHOT.jar
```

Flyway applies migrations at startup. Runtime shipment notifications require reachable Identity, Dispatch, and Tracking APIs.
