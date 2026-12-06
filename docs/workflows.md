# ParcelFlow Workflows

## Customer

1. Register using `POST /api/auth/register`. Public registration creates a CUSTOMER account only.
2. Log in using `POST /api/auth/login` and use the signed bearer token for later calls.
3. Optionally request a quote with `POST /api/pricing/quote`. Pricing is indicative and is not reserved or persisted.
4. Book a shipment with `POST /api/shipments`. The service derives `customerId` from the verified JWT and returns a generated tracking number with booking status `CREATED`.
5. View owned bookings using `GET /api/shipments`; open one with `GET /api/shipments/{id}`. Shipment and tracking reads are scoped to the signed user ID.
6. Follow the event timeline with `GET /api/tracking/shipments/{shipmentId}`. Dispatch assignment events and subsequent partner status updates are kept separate from the original booking record.
7. When delivery code verification is needed, request a code using `POST /api/accountability/shipments/{shipmentId}/delivery-otp` and give it to the delivery partner through the intended delivery process. The API returns the code to the authenticated customer caller; no SMS/email delivery is implemented.
8. Open and review disputes through the customer accountability endpoints. Review updates and audit data are stored by Accountability.
9. Read and mark in-app notifications through `/api/notifications`.

The customer portal provides registration/login, quote and booking forms, shipment list/details, timeline display, dispute and delivery-code interactions, and notifications. Local browser verification confirmed registration, login, shipment booking, and shipment detail display; the API workflow also confirmed quote, ownership enforcement, tracking, delivery-code, and notification behavior. Dispute handling is implemented but was not part of the end-to-end verification.

## Administrator

1. Obtain an ADMIN identity through a trusted operator process. Public customer registration cannot assign privileged roles.
2. Sign in through Identity. The API Gateway routes requests but services validate the token themselves.
3. Review shipment records through Shipment's admin endpoints.
4. Register an existing DELIVERY_PARTNER identity using `POST /api/admin/partners`. Dispatch verifies the role through Identity, then creates a pending partner profile.
5. Review the profile and verify/reject it. Activation is an explicit Dispatch-owned state.
6. Assign a shipment using `POST /api/admin/dispatch/{shipmentId}/assign`; reassignments and cancellation require a reason and preserve assignment history.
7. Review disputes and notification activity through the admin-only APIs and portal.

Admin identities and delivery-partner identities are not created by the public registration API. An external trusted provisioning procedure is still required.

## Delivery partner

1. A trusted operator provisions an Identity account with `DELIVERY_PARTNER`. An administrator registers, verifies and activates the corresponding Dispatch profile.
2. Sign in and view only the authenticated partner's assignments using `/api/partner/assignments`.
3. Accept or reject an assignment. A rejection includes a reason; the partner ID is derived from the JWT, never from the body.
4. Use the assignment's stored shipment snapshot to prepare delivery without direct database access to Shipment.
5. Record status changes using `POST /api/tracking/shipments/{shipmentId}/events`. Tracking verifies the active partner assignment and validates event transitions.
6. Request a customer in-app update using `POST /api/notifications/shipment-updates` after an event is saved. Notification checks that the latest tracking event was recorded by this partner and that the assignment is still active; duplicate event notifications are constrained in its own database.
7. Submit delivery proof metadata using the Accountability API. A `DELIVERED` tracking event is accepted only after the delivery code has been verified.

## Service ownership through the lifecycle

```text
Identity: account and access token
Pricing: indicative calculation
Shipment: booking and customer ownership
Dispatch: partner verification, assignment and assignment history
Tracking: chronological operational events
Accountability: delivery verification, proof metadata, dispute and audit records
Notification: in-app user messages
Gateway: routing and CORS, not business authorization
```

These are synchronous REST interactions. There is no Kafka/Redis event stream, automatic retry, email/SMS delivery, real-time GPS feed, carrier integration, or atomic transaction spanning services.

## Local verification record

The local run recorded on 2026-12-06 used synthetic identities and shipment data. It verified all eight backend health endpoints, MySQL 8 and six Flyway-managed schemas, and browser login/navigation for Customer, Admin, and Delivery Partner roles. The end-to-end API flow completed customer registration/login, quote, shipment creation and cross-customer access denial, partner onboarding/verification, assignment and acceptance, pickup/transit/out-for-delivery/delivered events, delivery-code verification, proof metadata, dispatch history, and customer notification delivery.

This is a manual local verification record, not a production deployment claim. The browser test did not automate every portal feature; specifically, customer/admin dispute resolution and production email/SMS delivery were not verified.
