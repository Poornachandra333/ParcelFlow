# API Gateway

The API Gateway is a stateless Spring Cloud Gateway application. It routes service API paths and applies a CORS allowlist for the customer, admin, and delivery-partner portals. It is not an authorization boundary: each downstream service validates the JWT and enforces roles/ownership independently.

## Requirements and configuration

Java 21, Maven 3.9+. The container port defaults to `8080`; Compose publishes it as host port `8088`.

| Environment variable | Purpose |
| --- | --- |
| `SERVER_PORT` | Gateway port; defaults to `8080` |
| `IDENTITY_UPSTREAM_URL` | Identity base URL (default `http://identity-service:8081`) |
| `SHIPMENT_UPSTREAM_URL` | Shipment base URL (default `http://shipment-service:8082`) |
| `PRICING_UPSTREAM_URL` | Pricing base URL (default `http://pricing-service:8083`) |
| `DISPATCH_UPSTREAM_URL` | Dispatch base URL (default `http://dispatch-service:8084`) |
| `TRACKING_UPSTREAM_URL` | Tracking base URL (default `http://tracking-service:8085`) |
| `ACCOUNTABILITY_UPSTREAM_URL` | Accountability base URL (default `http://accountability-service:8086`) |
| `NOTIFICATION_UPSTREAM_URL` | Notification base URL (default `http://notification-service:8087`) |
| `CUSTOMER_PORTAL_ORIGIN` | Exact CORS origin, default `http://localhost:5173` |
| `ADMIN_PORTAL_ORIGIN` | Exact CORS origin, default `http://localhost:5174` |
| `PARTNER_PORTAL_ORIGIN` | Exact CORS origin, default `http://localhost:5175` |

The Gateway configures bounded connection/response timeouts, exposes only `/actuator/health`, and allows only the configured portal origins, API methods, and `Authorization`/`Content-Type` headers. Credentialed CORS is disabled.

## Routes

Routes cover auth and identity-admin lookup, shipments, pricing, dispatch, tracking, accountability, and notifications. `/actuator/health` is the Gateway's own health endpoint; individual services also expose health on their direct ports.

## Build and run

```powershell
mvn -DskipTests package
java -jar target/api-gateway-0.1.0-SNAPSHOT.jar
```

Set upstream URLs to reachable services before launching outside Compose. A successful build does not verify the routes against live services.
