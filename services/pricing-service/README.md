# ParcelFlow Pricing Service

The Pricing Service calculates transparent, stateless shipment quotes. It runs on Java 21 / Spring Boot 3.5 at port `8083`. Because quotes are deterministic from the configured rules and request, this service does not persist quote results or require a database.

## Pricing model

```text
total = base charge
      + (package weight in kg × per-kg charge)
      + delivery-zone charge
      + delivery-speed surcharge
```

Amounts are rounded to two decimal places using HALF_UP rounding. The default currency is INR. Zones are configured bands (`LOCAL`, `REGIONAL`, `NATIONAL`), not live distance or route calculations. Delivery speeds are `STANDARD` and `EXPRESS`.

All amounts and the maximum accepted weight can be configured through environment variables. Defaults are intended as portfolio/demo values, not carrier tariffs.

## Prerequisites and build

- Java 21
- Maven 3.9+

From the repository root:

```powershell
mvn '-Dmaven.test.skip=true' -f services/pricing-service/pom.xml clean package
```

## Configure and run

Set the same JWT secret and issuer used by Identity Service. The secret must contain at least 32 UTF-8 bytes.

```powershell
$secureJwtSecret = Read-Host 'Identity JWT signing secret' -AsSecureString
$env:IDENTITY_JWT_SECRET = (New-Object System.Net.NetworkCredential('', $secureJwtSecret)).Password
$env:IDENTITY_JWT_ISSUER = 'parcelflow-identity'
java -jar services/pricing-service/target/pricing-service-0.1.0-SNAPSHOT.jar
```

The service validates HS256 signature, issuer, and token time claims. Only a CUSTOMER token can request a quote. It does not log tokens.

## Environment variables

| Variable | Required | Default |
| --- | --- | --- |
| `IDENTITY_JWT_SECRET` | Yes | Shared HS256 secret; at least 32 UTF-8 bytes |
| `IDENTITY_JWT_ISSUER` | No | `parcelflow-identity` |
| `PRICING_CURRENCY` | No | `INR` |
| `PRICING_BASE_CHARGE` | No | `50.00` |
| `PRICING_PER_KG_CHARGE` | No | `15.00` |
| `PRICING_MAX_PACKAGE_WEIGHT_KG` | No | `1000.000` |
| `PRICING_ZONE_LOCAL` | No | `0.00` |
| `PRICING_ZONE_REGIONAL` | No | `40.00` |
| `PRICING_ZONE_NATIONAL` | No | `100.00` |
| `PRICING_SPEED_STANDARD` | No | `0.00` |
| `PRICING_SPEED_EXPRESS` | No | `75.00` |

Configuration is validated at startup; every zone and speed must have a non-negative configured amount. No `.env` file is needed.

## API

### `POST /api/pricing/quote`

Requires `Authorization: Bearer <customer-access-token>`.

```json
{
  "packageWeightKg": 2.5,
  "deliveryZone": "REGIONAL",
  "deliverySpeed": "EXPRESS"
}
```

Returns the selected options and a line-item breakdown. With the defaults above the result is INR 202.50: base 50.00, weight 37.50, zone 40.00, express 75.00.

Invalid weights, missing values, unsupported enum values, and unknown JSON properties produce a safe `application/problem+json` response.

### `GET /actuator/health`

Public health endpoint; health details are not exposed.

## Container image

Build from this directory after packaging:

```powershell
docker build -t parcelflow/pricing-service:local .
```

The image uses a non-root JRE runtime. Supply the JWT and optional pricing settings at container runtime.

## Limitations

- Delivery zones approximate distance bands; no maps or routing service is used.
- Rates are configurable demo values, not a live carrier tariff.
- Quotes are not persisted or reserved, and Shipment Service does not currently enforce a quote during booking.
