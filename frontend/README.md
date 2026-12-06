# ParcelFlow Portals

Three JavaScript/React portals share UI and API helpers in `shared/`:

- Customer Portal: register, sign in, request a quote, book/view shipments, review status history and use customer accountability/inbox features.
- Admin Portal: review shipments, manage partner profiles and dispatch, review disputes, and manage notifications.
- Delivery Partner Portal: inspect and accept assignments, record tracking milestones, submit proof metadata, and request customer shipment notifications.

## Requirements

Node.js 20+ and npm. Each portal is an independent Vite package with its own `package-lock.json`; shared modules are loaded from `frontend/shared`.

## Development

Install dependencies and run the relevant portal from the repository root:

```powershell
npm ci --prefix frontend\customer-portal
npm run dev --prefix frontend\customer-portal
```

Use `frontend\admin-portal` for the Admin Portal or `frontend\delivery-partner-portal` for the Delivery Partner Portal. Their development ports are 5174 and 5175; Customer Portal uses 5173.

The API URL is set at build time with `VITE_API_BASE_URL`, defaulting to `http://localhost:8088` (the API Gateway host port). Configure the Gateway's CORS allowlist with the exact portal origins. No credentials or API tokens are embedded into the built assets.

## Validation and containers

Each package has `build` and `test` scripts:

```powershell
npm run build --prefix frontend\customer-portal
npm test --prefix frontend\customer-portal
```

Repeat for the other portals. Tests use Node's built-in test runner for shared portal role-access logic; they are not browser end-to-end tests. Each portal Dockerfile uses a Node build stage followed by Nginx to serve its static assets.

The portals store access tokens in browser `sessionStorage`. Production deployments should review the session model, CSP/XSS protections, accessibility, and browser-level end-to-end coverage.
