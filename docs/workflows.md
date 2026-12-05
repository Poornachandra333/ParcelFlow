# Planned Workflows

These workflows describe intended roles and interactions. They are planning material only; none of the flows are implemented yet.

## Customer

1. Register or sign in and access the customer portal.
2. Create a shipment request with the required sender, recipient, and parcel details.
3. Review the shipment summary and receive a shipment reference after acceptance.
4. Open the tracking view to see the current shipment status and available status history.
5. Receive relevant notifications as the shipment progresses.
6. Review completed shipments and their final delivery status.

Customers should be able to access only their own shipment information.

## Administrator

1. Sign in to the administrator portal with an authorized account.
2. Review operational shipment queues and status exceptions.
3. Inspect shipment details and resolve permitted data or workflow issues.
4. Coordinate or update delivery assignments through dispatch operations.
5. Review tracking progress and investigate delayed or failed deliveries.
6. Monitor operational activity and relevant notification outcomes.

Administrative actions should be authorized by role and recorded for operational traceability.

## Delivery partner

1. Sign in to the delivery partner portal with an authorized account.
2. Review assigned deliveries and the information needed to complete them.
3. Accept or acknowledge assigned work where the operational policy requires it.
4. Update delivery progress as milestones occur.
5. Record a delivery outcome, including an exception when delivery cannot be completed.
6. Review completed work and any follow-up assignments.

Partner updates should be attributable to the acting partner and reflected in the shipment's tracking history.

## Cross-role shipment lifecycle

A customer request is recorded by the shipment workflow, coordinated for delivery, and updated as operational milestones are reported. The tracking workflow presents the status history to authorized users, while the notification workflow can inform relevant participants when configured events occur. The exact statuses, exception handling, and notification policies remain to be specified.
