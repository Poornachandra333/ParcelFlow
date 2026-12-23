# ParcelFlow browser simulation

This folder contains a browser-only simulation of the existing ParcelFlow application.

## What gets deployed

GitHub Pages builds the actual three React/Vite portal applications from the frontend source:

- Customer Portal: existing frontend/customer-portal application.
- Admin Portal: existing frontend/admin-portal application.
- Delivery Partner Portal: existing frontend/delivery-partner-portal application.

The same API calls used by those screens are intercepted in simulation mode by the adapter implementation in frontend/shared/simulation-api.js. The simulation/src/mock-api.js entry re-exports it. Keeping the implementation in frontend/shared also preserves the existing frontend Docker build context. The adapter implements the routes and response DTO shapes consumed by the portals and persists demo data in browser localStorage. The active login token remains in sessionStorage, matching the existing frontend session behavior.

## Publish on GitHub Pages

The workflow at .github/workflows/static.yml builds the three portals in simulation mode and publishes simulation/site.

1. Push these changes to the repository's main branch.
2. Open GitHub → ParcelFlow → Settings → Pages.
3. Under Build and deployment, choose GitHub Actions.
4. Open the Actions tab and wait for Deploy static content to Pages to finish successfully.
5. Open https://poornachandra333.github.io/ParcelFlow/.

Portal paths:
- /customer/
- /admin/
- /partner/

The workflow creates 404.html copies for each portal so client-side routes can load after refreshing a nested URL.

## Demo credentials

| Role | Email | Password | Identity ID |
|---|---|---|---:|
| Customer | customer@parcelflow.demo | Customer@12345 | 1 |
| Admin | admin@parcelflow.demo | Admin@123456 | 2 |
| Verified delivery partner | partner@parcelflow.demo | Partner@123456 | 3 |
| Pending partner applicant | applicant@parcelflow.demo | Applicant@12345 | 4 |

A sample shipment (PF-DEMO-0001) is preloaded and assigned to partner ID 3. The customer portal can also register additional customer demo accounts.

## End-to-end walkthrough

1. Sign in as the customer and book a new shipment.
2. Sign in as admin. Open Delivery partners to verify pending applicant ID 4, or use the verified partner ID 3. Open Dispatch and assign the new shipment to an active, verified partner.
3. Sign in as the delivery partner. Accept the assignment, then record PICKED_UP, IN_TRANSIT, and OUT_FOR_DELIVERY updates.
4. Sign in as the shipment's customer and request the six-digit delivery code from shipment details.
5. Return to the partner portal, enter the code, mark the shipment delivered, and record proof metadata.
6. Return to the customer portal to review the tracking timeline and inbox notifications. Admin can review and resolve disputes.

## Reset the demo

Use Reset browser demo data on the simulation landing page. It clears the simulation database key and active simulation login from the current browser. Clearing this site's data in browser settings also resets it.

## Fidelity and limitations

- The simulator mirrors the API routes, response shapes, role checks, principal state transitions, pricing defaults, and cross-portal workflows used by the existing applications.
- Pricing defaults match the pricing service configuration: INR 50 base charge, INR 15/kg, INR 0/40/100 zone charges, and INR 0/75 speed surcharges.
- Tracking transitions mirror TrackingService. Delivery completion requires an OTP verified by the assigned partner; proof requires that verification.
- The demo database is local to one browser profile. It does not sync between visitors, devices, or the real MySQL backend.
- Passwords and simulated OTPs are demo data in browser storage. Do not enter real personal information, credentials, or shipment data.
- It does not run the Java microservices, MySQL, Flyway, BCrypt/JWT cryptography, network calls, or real production authorization. A simulation token is not a real JWT.
- This is for portfolio demonstration and UI/workflow testing, not production use.

To run the real backend, use the root compose.yaml instructions in the main project README. The simulation remains separate from that deployment.
