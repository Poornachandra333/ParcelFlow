# ParcelFlow

ParcelFlow is a planned distributed logistics and shipment tracking platform. It is intended to connect customers, administrators, and delivery partners through a set of focused services and web experiences.

## Planned capabilities

- Create and manage shipments, including shipment lifecycle and status visibility.
- Track shipment progress and present timely updates.
- Coordinate delivery partners and shipment assignments.
- Provide operational tools for administrators.
- Notify customers and delivery partners about relevant shipment events.

## Project layout

- `services/` — planned Java services, built with Maven.
- `frontend/` — planned React web applications.
- `docs/` — architecture and workflow notes.

The service and frontend directories currently contain placeholders only. Application code has not been started.

## Technology direction

- Backend: Java and Maven.
- Web applications: React and Node.js tooling.
- Relational database: MySQL 8 only.
- Architecture: independently owned services communicating through defined APIs and asynchronous events where appropriate.

Specific framework versions, deployment infrastructure, and messaging technology will be selected as implementation requirements are established.

## Documentation

- [Planned architecture](docs/architecture.md)
- [Planned workflows](docs/workflows.md)

## Development status

This repository contains the initial project foundation and planning documentation. No application services, frontend features, or database migrations have been implemented yet.
