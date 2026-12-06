# Planned Workflows

These workflows distinguish implemented behavior from planned operations. All backend services are independently runnable; no API Gateway currently fronts them.

## Customer

1. Register through Identity Service; public registration creates a `CUSTOMER` account.
2. Log in to receive a signed bearer access token.
3. Optionally request a quote from Pricing Service with package weight, a configured delivery zone, and delivery speed.
4. Submit recipient, pickup, delivery, package description, and package weight to Shipment Service.
5. Receive a shipment ID, generated tracking number, and initial `CREATED` booking status.
6. List or retrieve only shipments associated with the customer ID in the signed token.

Steps 1–6 are supported by the implemented Identity, Pricing, and Shipment APIs. A quote is indicative and is not reserved or persisted. Customer tracking history, notifications, and portals are planned.

## Administrator

1. Obtain an administrator account through a trusted process; public customer registration cannot create one.
2. Authenticate and receive an Identity Service JWT with the `ADMIN` role.
3. List shipments or retrieve shipment details using the admin-only Shipment Service endpoints.
4. Register an existing Identity account whose role is `DELIVERY_PARTNER` in Dispatch. Dispatch verifies the role through Identity and creates a `PENDING` partner profile.
5. Review the profile and verify or reject it. Verification state and activation are owned by Dispatch, not Identity.
6. Assign a shipment to a verified, active partner. Dispatch checks that the shipment exists through Shipment's admin API and records the assignment attempt.
7. Reassign with a required reason, cancel with a reason, or inspect the current record and assignment history.

Shipment listing and detail reads, partner verification, assignment, reassignment, cancellation, and assignment history are implemented. Broader operational exception handling, audit across services, and notification review are planned.

## Delivery partner

An administrator or trusted operator must first provision the Identity account with the `DELIVERY_PARTNER` role; the public registration API cannot grant that role. An administrator registers that account in Dispatch, then verifies and activates its Dispatch-owned partner profile. Dispatch does not collect government ID numbers or identity documents.

A partner authenticates with a DELIVERY_PARTNER token. The partner views assignments scoped to the token's numeric `uid`, then accepts or rejects a current assignment. Rejection requires a reason and moves the dispatch to `REASSIGNMENT_REQUIRED`; the prior attempt remains in history. A partner ID in the request body is never used to determine who is acting.

Delivery completion events and tracking history are not implemented. Future partner updates should be attributable to the acting partner and reflected in a separate tracking service.

## Cross-role shipment lifecycle

Today, customer bookings are stored in Shipment Service, indicative quotes are calculated by Pricing Service, and administrator-managed assignments are persisted in Dispatch Service. The generated tracking number is not backed by tracking events. Delivery milestones, tracking history, notifications, and cross-service exception workflows remain future work.
