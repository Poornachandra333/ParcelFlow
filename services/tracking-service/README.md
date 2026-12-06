# Tracking Service

The Tracking Service stores shipment status events in its own MySQL 8 database and returns role-scoped timelines. It does not own shipment bookings or dispatch assignments.

## Requirements and local configuration

Java 21, Maven 3.9+, and MySQL 8. The service defaults to port `8085`.

| Environment variable | Purpose |
| --- | --- |
| `TRACKING_DB_URL` | JDBC URL for `tracking_db` |
| `TRACKING_DB_USERNAME` / `TRACKING_DB_PASSWORD` | Account limited to `tracking_db`; Flyway needs schema privileges |
| `IDENTITY_JWT_SECRET` | Shared HS256 secret used by Identity |
| `IDENTITY_JWT_ISSUER` | Defaults to `parcelflow-identity` |
| `SHIPMENT_SERVICE_URL` | Defaults to `http://localhost:8082` |
| `DISPATCH_SERVICE_URL` | Defaults to `http://localhost:8084` |
| `ACCOUNTABILITY_SERVICE_URL` | Defaults to `http://localhost:8086` |
| `SERVICE_CONNECT_TIMEOUT` / `SERVICE_READ_TIMEOUT` | REST client bounds |
| `PARCELFLOW_ALLOW_INTERNAL_HTTP` | Defaults to false; only enable on an isolated internal network |

Create `tracking_db` and `tracking_app` in MySQL 8. Never point this service at another service's schema.

## API

All paths require a valid Identity JWT except health.

| Method | Path | Access |
| --- | --- | --- |
| `GET` | `/api/tracking/shipments/{shipmentId}` | Customer who owns the shipment, ADMIN, or currently assigned partner |
| `POST` | `/api/tracking/shipments/{shipmentId}/events` | DELIVERY_PARTNER with an active assignment |
| `GET` | `/actuator/health` | Public |

Events support `ASSIGNED`, `PICKED_UP`, `IN_TRANSIT`, `OUT_FOR_DELIVERY`, `DELIVERY_FAILED`, `DELIVERED`, and `RETURNED` transitions. Partners cannot create `CREATED` or `ASSIGNED` events. Completing as `DELIVERED` requires Accountability to confirm the delivery code first. The timeline returns a synthesized `CREATED` entry from Shipment when no persisted tracking events exist.

## Build and run

```powershell
mvn -DskipTests package
java -jar target/tracking-service-0.1.0-SNAPSHOT.jar
```

The service applies Flyway migrations at startup and validates entity mappings with Hibernate. Runtime behavior requires a reachable MySQL instance and the Shipment, Dispatch, and Accountability APIs. Build success alone does not verify those integrations.
