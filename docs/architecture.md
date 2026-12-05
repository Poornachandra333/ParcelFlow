# Planned Architecture

## Overview

ParcelFlow is planned as a distributed logistics and shipment tracking platform organized around independently deployable services. Each service will own its business responsibilities and data, while the React web applications will use supported service APIs rather than accessing databases directly.

This document describes a direction, not an implemented system. Service boundaries and integration details may be refined as requirements are confirmed.

## Planned components

### Web applications

- **Customer portal** — shipment creation, shipment history, and tracking views.
- **Administrator portal** — operational oversight, shipment management, and partner coordination.
- **Delivery partner portal** — assigned work, delivery progress, and completion updates.

The portals are planned as React applications. They will communicate with backend APIs over authenticated HTTP interfaces.

### Backend services

- **API gateway** — public entry point for portal requests; routes requests to the appropriate service and applies shared edge policies.
- **Identity service** — account identity, authentication, and role-based authorization for customers, administrators, and delivery partners.
- **Shipment service** — shipment records, customer shipment requests, and shipment lifecycle coordination.
- **Tracking service** — shipment status history and tracking queries, including updates received from operations and delivery partners.
- **Dispatch service** — delivery partner records, shipment assignment, and delivery task coordination.
- **Notification service** — delivery of shipment-related notifications through channels selected during implementation.

Services are planned as Java applications managed with Maven. The Identity Service is the first service implementation; the other components remain planned.

## Data ownership and persistence

MySQL 8 is the sole planned relational database. Each service that needs relational persistence will own its schema and access it through that service; other services and web applications must not read or write it directly. Cross-service data exchange will use service APIs or integration events rather than shared-table access.

The specific schema, retention rules, and consistency guarantees remain to be designed alongside the relevant service requirements.

## Service communication

Synchronous APIs will support request/response operations such as account access, shipment queries, and administrative actions. Asynchronous events may be used for lifecycle changes and downstream reactions, such as tracking updates triggering notifications. The message broker and event contracts have not yet been selected.

Service interfaces should be versioned and documented. Integrations should define ownership, failure handling, and idempotency expectations before implementation.

## Cross-cutting concerns

- Enforce authentication and role-based authorization at service boundaries.
- Keep credentials, tokens, private keys, and environment-specific configuration outside source control.
- Define structured logs, health checks, metrics, and distributed tracing as part of deployment design.
- Use explicit timeouts and observable error handling for inter-service calls.
- Protect customer and shipment data with appropriate access controls and retention policies.

## Repository structure

```text
docs/
services/
  api-gateway/
  identity-service/
  shipment-service/
  tracking-service/
  dispatch-service/
  notification-service/
frontend/
  customer-portal/
  admin-portal/
  delivery-partner-portal/
```

The Identity Service directory contains its implementation and database migration. The other service and frontend directories contain placeholders only; no other services, frontends, or infrastructure have been implemented.
