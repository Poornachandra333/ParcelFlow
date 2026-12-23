// ParcelFlow browser-only API simulation.
// Mirrors the HTTP routes and response shapes used by the real React portals.
// Demo records persist in localStorage. The active login remains in sessionStorage.

const DB_KEY = "parcelflow-simulation-db-v1";
const iso = (minutesAgo = 0) => new Date(Date.now() - minutesAgo * 60000).toISOString();
const makeId = () => window.crypto && window.crypto.randomUUID
  ? window.crypto.randomUUID()
  : String(Date.now()) + "-" + Math.random().toString(16).slice(2);

function profile(user) {
  return { id: user.id, fullName: user.fullName, email: user.email, role: user.role };
}

function shipmentSummary(shipment) {
  if (!shipment) return null;
  return {
    customerId: shipment.customerId,
    trackingNumber: shipment.trackingNumber,
    recipientFullName: shipment.recipientFullName,
    recipientPhoneNumber: shipment.recipientPhoneNumber,
    pickupAddress: shipment.pickupAddress,
    deliveryAddress: shipment.deliveryAddress,
    packageDescription: shipment.packageDescription,
    packageWeightKg: shipment.packageWeightKg
  };
}

function seedDatabase() {
  const customer = { id: 1, fullName: "Demo Customer", email: "customer@parcelflow.demo", password: "Customer@12345", role: "CUSTOMER" };
  const admin = { id: 2, fullName: "Demo Administrator", email: "admin@parcelflow.demo", password: "Admin@123456", role: "ADMIN" };
  const partner = { id: 3, fullName: "Demo Delivery Partner", email: "partner@parcelflow.demo", password: "Partner@123456", role: "DELIVERY_PARTNER" };
  const applicant = { id: 4, fullName: "New Partner Applicant", email: "applicant@parcelflow.demo", password: "Applicant@12345", role: "DELIVERY_PARTNER" };
  const shipment = {
    id: 5001, trackingNumber: "PF-DEMO-0001", customerId: customer.id,
    recipientFullName: "Aarav Sharma", recipientPhoneNumber: "9876543210",
    pickupAddress: "ParcelFlow Demo Hub, Hyderabad",
    deliveryAddress: "Demo Delivery Address, Vijayawada",
    packageDescription: "Laptop accessories", packageWeightKg: 2.5,
    bookingStatus: "CREATED", createdAt: iso(150), updatedAt: iso(150)
  };
  const dispatch = {
    id: 7001, shipmentId: shipment.id, status: "ASSIGNED",
    currentPartnerId: partner.id, lastChangeReason: null,
    createdAt: iso(120), updatedAt: iso(120)
  };
  const assignment = {
    id: 9001, shipmentId: shipment.id, partnerUserId: partner.id,
    assignedByUserId: admin.id, status: "ASSIGNED", reason: null,
    assignedAt: iso(120), updatedAt: iso(120)
  };
  return {
    version: 1,
    users: [customer, admin, partner, applicant],
    sessions: {},
    shipments: [shipment],
    dispatches: [dispatch],
    assignments: [assignment],
    partners: [
      {
        identityUserId: partner.id, displayName: partner.fullName,
        verificationStatus: "VERIFIED", active: true, verifiedByUserId: admin.id,
        verifiedAt: iso(130), rejectionReason: null, createdAt: iso(140), updatedAt: iso(130)
      },
      {
        identityUserId: applicant.id, displayName: applicant.fullName,
        verificationStatus: "PENDING", active: false, verifiedByUserId: null,
        verifiedAt: null, rejectionReason: null, createdAt: iso(30), updatedAt: iso(30)
      }
    ],
    trackingEvents: [
      {
        id: 10001, shipmentId: shipment.id, status: "CREATED", actorUserId: customer.id,
        description: "Shipment created", locationLabel: null, latitude: null, longitude: null,
        eventAt: iso(150), recordedAt: iso(150)
      },
      {
        id: 10002, shipmentId: shipment.id, status: "ASSIGNED", actorUserId: admin.id,
        description: "Shipment assigned to delivery partner", locationLabel: null,
        latitude: null, longitude: null, eventAt: iso(120), recordedAt: iso(120)
      }
    ],
    otpChallenges: {},
    proofs: [],
    disputes: [],
    notifications: [
      {
        id: 11001, recipientUserId: customer.id, createdByUserId: admin.id,
        type: "SHIPMENT_BOOKED", title: "Shipment booked",
        message: "Your demo shipment PF-DEMO-0001 is booked.",
        resourceType: "SHIPMENT", resourceId: shipment.id, sourceEventId: null,
        createdAt: iso(145), readAt: null
      },
      {
        id: 11002, recipientUserId: partner.id, createdByUserId: admin.id,
        type: "DISPATCH_ASSIGNED", title: "New shipment assignment",
        message: "Shipment 5001 has been assigned to you.",
        resourceType: "SHIPMENT", resourceId: shipment.id, sourceEventId: null,
        createdAt: iso(118), readAt: null
      }
    ],
    nextIds: {
      user: 5, shipment: 5002, dispatch: 7002, assignment: 9002,
      tracking: 10003, notification: 11003, dispute: 12001, proof: 13001
    }
  };
}

function readDatabase() {
  try {
    const raw = window.localStorage.getItem(DB_KEY);
    if (raw) {
      const stored = JSON.parse(raw);
      if (stored && stored.version === 1 && Array.isArray(stored.users)) return stored;
    }
  } catch (error) {
    // Corrupt or unavailable saved state starts a new demo.
  }
  const fresh = seedDatabase();
  window.localStorage.setItem(DB_KEY, JSON.stringify(fresh));
  return fresh;
}

function writeDatabase(database) {
  window.localStorage.setItem(DB_KEY, JSON.stringify(database));
}

function copy(value) {
  return value === undefined ? undefined : JSON.parse(JSON.stringify(value));
}

function paged(items, url) {
  const pageNumber = Math.max(0, Number(url.searchParams.get("page") || 0));
  const pageSize = Math.max(1, Math.min(100, Number(url.searchParams.get("size") || 20)));
  const start = pageNumber * pageSize;
  const content = items.slice(start, start + pageSize);
  return {
    content,
    pageable: { pageNumber, pageSize, offset: start, paged: true, unpaged: false },
    totalElements: items.length,
    totalPages: Math.ceil(items.length / pageSize),
    size: pageSize,
    number: pageNumber,
    first: pageNumber === 0,
    last: start + pageSize >= items.length,
    empty: content.length === 0
  };
}

function eventList(database, shipmentId) {
  return database.trackingEvents
    .filter((item) => item.shipmentId === shipmentId)
    .sort((a, b) => new Date(a.eventAt) - new Date(b.eventAt) || a.id - b.id);
}

function activeAssignment(database, shipmentId, partnerId) {
  return database.assignments
    .filter((item) => item.shipmentId === shipmentId
      && (partnerId == null || item.partnerUserId === partnerId)
      && ["ASSIGNED", "ACCEPTED"].includes(item.status))
    .sort((a, b) => new Date(b.assignedAt) - new Date(a.assignedAt))[0] || null;
}

function createNotification(database, recipientUserId, createdByUserId, body) {
  const item = {
    id: database.nextIds.notification++, recipientUserId, createdByUserId,
    type: body.type || "GENERAL", title: body.title || "ParcelFlow update",
    message: body.message || "", resourceType: body.resourceType || null,
    resourceId: body.resourceId == null ? null : Number(body.resourceId),
    sourceEventId: body.sourceEventId == null ? null : Number(body.sourceEventId),
    createdAt: iso(), readAt: null
  };
  database.notifications.unshift(item);
  return item;
}

function addTrackingEvent(database, shipmentId, actorUserId, status, description, locationLabel) {
  const item = {
    id: database.nextIds.tracking++, shipmentId, status, actorUserId,
    description: description || status.toLowerCase().replaceAll("_", " "),
    locationLabel: locationLabel || null, latitude: null, longitude: null,
    eventAt: iso(), recordedAt: iso()
  };
  database.trackingEvents.push(item);
  return item;
}

function assignmentResponse(database, assignment) {
  const dispatch = database.dispatches.find((item) => item.shipmentId === assignment.shipmentId);
  const shipment = database.shipments.find((item) => item.id === assignment.shipmentId);
  return {
    assignmentId: assignment.id, shipmentId: assignment.shipmentId,
    assignmentStatus: assignment.status, dispatchStatus: dispatch ? dispatch.status : "UNASSIGNED",
    assignedAt: assignment.assignedAt, assignedByUserId: assignment.assignedByUserId,
    shipment: shipmentSummary(shipment)
  };
}

function dispatchResponse(database, dispatch) {
  return {
    id: dispatch.id, shipmentId: dispatch.shipmentId, status: dispatch.status,
    currentPartnerId: dispatch.currentPartnerId, lastChangeReason: dispatch.lastChangeReason,
    shipment: shipmentSummary(database.shipments.find((item) => item.id === dispatch.shipmentId)),
    createdAt: dispatch.createdAt, updatedAt: dispatch.updatedAt
  };
}

function historyResponse(assignment) {
  return {
    id: assignment.id, partnerUserId: assignment.partnerUserId,
    assignedByUserId: assignment.assignedByUserId, status: assignment.status,
    reason: assignment.reason, assignedAt: assignment.assignedAt, updatedAt: assignment.updatedAt
  };
}

function createHttpError(config, status, message) {
  const error = new Error(message);
  error.config = config;
  error.response = {
    data: { message }, status, statusText: String(status),
    headers: { "content-type": "application/json" }, config
  };
  return error;
}

export function createSimulationAdapter() {
  return async function simulationAdapter(config) {
    const database = readDatabase();
    const method = String(config.method || "GET").toUpperCase();
    const url = new URL(config.url || "/", window.location.origin);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    let body = config.data || {};
    if (typeof body === "string") {
      try { body = JSON.parse(body); } catch (error) { body = {}; }
    }

    const headerValue = config.headers && (
      (typeof config.headers.get === "function" && config.headers.get("Authorization"))
      || config.headers.Authorization || config.headers.authorization
    );
    const token = String(headerValue || "").replace(/^Bearer\s+/i, "");
    const session = token ? database.sessions[token] : null;
    const user = session && session.expiresAt > Date.now()
      ? database.users.find((item) => item.id === session.userId)
      : null;

    const save = () => writeDatabase(database);
    const respond = (data, status = 200) => {
      save();
      return {
        data: copy(data), status, statusText: status === 201 ? "Created" : "OK",
        headers: { "content-type": "application/json" }, config
      };
    };
    const reject = (status, message) => { throw createHttpError(config, status, message); };
    const requireUser = () => {
      if (!user) reject(401, "Sign in to continue.");
      return user;
    };
    const requireRole = (...roles) => {
      const current = requireUser();
      if (!roles.includes(current.role)) reject(403, "Your account is not allowed to perform this action.");
      return current;
    };
    const getShipment = (id) => database.shipments.find((item) => item.id === Number(id));
    const getDispatch = (id) => database.dispatches.find((item) => item.shipmentId === Number(id));
    const requireShipment = (id) => {
      const shipment = getShipment(id);
      if (!shipment) reject(404, "Shipment was not found.");
      return shipment;
    };
    const requireShipmentAccess = (id, current) => {
      const shipment = requireShipment(id);
      if (current.role === "CUSTOMER" && shipment.customerId !== current.id) reject(404, "Shipment was not found.");
      if (current.role === "DELIVERY_PARTNER" && !activeAssignment(database, shipment.id, current.id)) reject(404, "Active shipment assignment was not found.");
      return shipment;
    };
    const requirePartnerAssignment = (shipmentId, current) => {
      const assignment = activeAssignment(database, Number(shipmentId), current.id);
      const dispatch = getDispatch(shipmentId);
      if (!assignment || !dispatch || !["ASSIGNED", "ACCEPTED"].includes(dispatch.status)) {
        reject(404, "Active shipment assignment was not found.");
      }
      return assignment;
    };

    // Identity Service
    if (method === "POST" && path === "/api/auth/register") {
      const fullName = String(body.fullName || "").trim();
      const email = String(body.email || "").trim().toLowerCase();
      const password = String(body.password || "");
      if (!fullName || fullName.length > 120 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        reject(400, "Enter a valid name and email address.");
      }
      if (password.length < 12 || password.length > 72) reject(400, "Password must contain between 12 and 72 characters.");
      if (database.users.some((item) => item.email.toLowerCase() === email)) reject(409, "An account with this email already exists.");
      const role = String(body.role || "CUSTOMER").trim().toUpperCase();
      if (!["CUSTOMER", "ADMIN", "DELIVERY_PARTNER"].includes(role)) {
        reject(400, "Choose a supported ParcelFlow account role.");
      }
      const created = { id: database.nextIds.user++, fullName, email, password, role };
      database.users.push(created);
      if (role === "DELIVERY_PARTNER") {
        database.partners.push({
          identityUserId: created.id,
          displayName: created.fullName,
          verificationStatus: "PENDING",
          active: false,
          verifiedByUserId: null,
          verifiedAt: null,
          rejectionReason: null,
          createdAt: iso(),
          updatedAt: iso()
        });
      }
      return respond(profile(created), 201);
    }

    if (method === "POST" && path === "/api/auth/login") {
      const email = String(body.email || "").trim().toLowerCase();
      const account = database.users.find((item) => item.email.toLowerCase() === email && item.password === String(body.password || ""));
      if (!account) reject(401, "Email or password is incorrect.");
      const accessToken = "simulation-" + account.id + "-" + makeId();
      database.sessions[accessToken] = { userId: account.id, expiresAt: Date.now() + 8 * 60 * 60 * 1000 };
      return respond({ accessToken, tokenType: "Bearer", expiresIn: 28800 });
    }

    if (method === "GET" && path === "/api/auth/me") return respond(profile(requireUser()));

    // Shipment Service
    if (method === "POST" && path === "/api/shipments") {
      const current = requireRole("CUSTOMER");
      const fields = ["recipientFullName", "recipientPhoneNumber", "pickupAddress", "deliveryAddress", "packageDescription"];
      if (fields.some((key) => !String(body[key] || "").trim())) reject(400, "Complete all shipment details.");
      const weight = Number(body.packageWeightKg);
      if (!Number.isFinite(weight) || weight <= 0 || weight > 99999) reject(400, "Package weight must be greater than zero.");
      const id = database.nextIds.shipment++;
      const shipment = {
        id, trackingNumber: "PF-" + new Date().getFullYear() + "-" + String(id).padStart(6, "0"),
        customerId: current.id, recipientFullName: String(body.recipientFullName).trim(),
        recipientPhoneNumber: String(body.recipientPhoneNumber).trim(),
        pickupAddress: String(body.pickupAddress).trim(), deliveryAddress: String(body.deliveryAddress).trim(),
        packageDescription: String(body.packageDescription).trim(), packageWeightKg: weight,
        bookingStatus: "CREATED", createdAt: iso(), updatedAt: iso()
      };
      database.shipments.unshift(shipment);
      addTrackingEvent(database, id, current.id, "CREATED", "Shipment created", null);
      return respond(shipment, 201);
    }

    if (method === "GET" && path === "/api/shipments") {
      const current = requireRole("CUSTOMER");
      return respond(database.shipments.filter((item) => item.customerId === current.id));
    }

    let match = path.match(/^\/api\/shipments\/(\d+)$/);
    if (method === "GET" && match) {
      const current = requireRole("CUSTOMER");
      return respond(requireShipmentAccess(match[1], current));
    }

    if (method === "GET" && path === "/api/admin/shipments") {
      requireRole("ADMIN");
      return respond(database.shipments);
    }

    match = path.match(/^\/api\/admin\/shipments\/(\d+)$/);
    if (method === "GET" && match) {
      requireRole("ADMIN");
      return respond(requireShipment(match[1]));
    }

    // Pricing defaults mirror services/pricing-service/src/main/resources/application.yml.
    if (method === "POST" && path === "/api/pricing/quote") {
      requireRole("CUSTOMER");
      const weight = Number(body.packageWeightKg);
      const zone = String(body.deliveryZone || "LOCAL");
      const speed = String(body.deliverySpeed || "STANDARD");
      if (!Number.isFinite(weight) || weight <= 0 || weight > 1000) reject(400, "Package weight must be between 0 and 1000 kg.");
      const zones = { LOCAL: 0, REGIONAL: 40, NATIONAL: 100 };
      const speeds = { STANDARD: 0, EXPRESS: 75 };
      if (!(zone in zones) || !(speed in speeds)) reject(400, "Choose a supported delivery zone and speed.");
      const weightCharge = Math.round(weight * 15 * 100) / 100;
      return respond({
        currency: "INR", packageWeightKg: weight, deliveryZone: zone, deliverySpeed: speed,
        baseCharge: "50.00", weightCharge: weightCharge.toFixed(2),
        distanceCharge: zones[zone].toFixed(2), speedSurcharge: speeds[speed].toFixed(2),
        totalAmount: (50 + weightCharge + zones[zone] + speeds[speed]).toFixed(2)
      });
    }

    // Admin partner verification.
    if (method === "GET" && path === "/api/admin/partners") {
      requireRole("ADMIN");
      return respond(database.partners);
    }

    if (method === "POST" && path === "/api/admin/partners") {
      requireRole("ADMIN");
      const identityUserId = Number(body.identityUserId);
      const identity = database.users.find((item) => item.id === identityUserId && item.role === "DELIVERY_PARTNER");
      if (!identity) reject(404, "An existing DELIVERY_PARTNER identity was not found.");
      if (database.partners.some((item) => item.identityUserId === identityUserId)) reject(409, "A partner profile already exists for this identity.");
      const item = {
        identityUserId, displayName: identity.fullName, verificationStatus: "PENDING",
        active: false, verifiedByUserId: null, verifiedAt: null, rejectionReason: null,
        createdAt: iso(), updatedAt: iso()
      };
      database.partners.push(item);
      return respond(item, 201);
    }

    match = path.match(/^\/api\/admin\/partners\/(\d+)\/(verify|reject|deactivate|activate)$/);
    if (method === "POST" && match) {
      const current = requireRole("ADMIN");
      const partner = database.partners.find((item) => item.identityUserId === Number(match[1]));
      if (!partner) reject(404, "Partner profile was not found.");
      const action = match[2];
      if (action === "verify") {
        if (partner.verificationStatus !== "PENDING") reject(409, "Only pending partner profiles can be verified.");
        partner.verificationStatus = "VERIFIED";
        partner.active = true;
        partner.verifiedByUserId = current.id;
        partner.verifiedAt = iso();
        partner.rejectionReason = null;
      } else if (action === "reject") {
        if (partner.verificationStatus !== "PENDING") reject(409, "Only pending partner profiles can be rejected.");
        partner.verificationStatus = "REJECTED";
        partner.active = false;
        partner.rejectionReason = String(body.reason || "Does not meet current onboarding requirements");
      } else if (action === "deactivate") {
        if (partner.verificationStatus !== "VERIFIED") reject(409, "Only verified partners can be deactivated.");
        partner.active = false;
      } else {
        if (partner.verificationStatus !== "VERIFIED") reject(409, "Only verified partners can be activated.");
        partner.active = true;
      }
      partner.updatedAt = iso();
      return respond(partner);
    }

    // Dispatch reads.
    if (method === "GET" && path === "/api/admin/dispatch") {
      requireRole("ADMIN");
      return respond(database.dispatches.map((item) => dispatchResponse(database, item)));
    }

    match = path.match(/^\/api\/admin\/dispatch\/(\d+)\/history$/);
    if (method === "GET" && match) {
      requireRole("ADMIN");
      return respond(database.assignments.filter((item) => item.shipmentId === Number(match[1])).map(historyResponse));
    }

    match = path.match(/^\/api\/admin\/dispatch\/(\d+)$/);
    if (method === "GET" && match) {
      requireRole("ADMIN");
      const dispatch = getDispatch(match[1]);
      if (!dispatch) reject(404, "Dispatch record was not found.");
      return respond(dispatchResponse(database, dispatch));
    }

    match = path.match(/^\/api\/admin\/dispatch\/(\d+)\/(assign|reassign|cancel)$/);
    if (method === "POST" && match) {
      const current = requireRole("ADMIN");
      const shipmentId = Number(match[1]);
      const action = match[2];
      requireShipment(shipmentId);
      let dispatch = getDispatch(shipmentId);

      if (action === "cancel") {
        if (!dispatch || dispatch.status === "CANCELLED") reject(404, "Active dispatch record was not found.");
        const reason = String(body.reason || "").trim();
        if (!reason) reject(400, "A cancellation reason is required.");
        dispatch.status = "CANCELLED";
        dispatch.lastChangeReason = reason;
        dispatch.currentPartnerId = null;
        dispatch.updatedAt = iso();
        const active = activeAssignment(database, shipmentId, null);
        if (active) {
          active.status = "CANCELLED";
          active.reason = reason;
          active.updatedAt = iso();
        }
        return respond(dispatchResponse(database, dispatch));
      }

      const partnerUserId = Number(body.partnerUserId);
      const partnerProfile = database.partners.find((item) => item.identityUserId === partnerUserId);
      if (!partnerProfile || partnerProfile.verificationStatus !== "VERIFIED" || !partnerProfile.active) reject(409, "Choose an active, verified delivery partner.");
      if (!database.users.some((item) => item.id === partnerUserId && item.role === "DELIVERY_PARTNER")) reject(404, "Delivery partner identity was not found.");
      if (action === "assign" && dispatch && dispatch.status !== "CANCELLED") reject(409, "This shipment already has an active dispatch record.");
      if (action === "reassign" && (!dispatch || dispatch.status === "CANCELLED")) reject(404, "An active dispatch record was not found.");
      if (action === "reassign" && !String(body.reason || "").trim()) reject(400, "A reason is required to reassign a shipment.");

      const previous = activeAssignment(database, shipmentId, null);
      if (previous) {
        previous.status = "SUPERSEDED";
        previous.reason = action === "reassign" ? String(body.reason).trim() : "Reassigned by operations";
        previous.updatedAt = iso();
      }
      if (!dispatch) {
        dispatch = {
          id: database.nextIds.dispatch++, shipmentId, status: "ASSIGNED",
          currentPartnerId: partnerUserId, lastChangeReason: null, createdAt: iso(), updatedAt: iso()
        };
        database.dispatches.push(dispatch);
      } else {
        dispatch.status = "ASSIGNED";
        dispatch.currentPartnerId = partnerUserId;
        dispatch.lastChangeReason = action === "reassign" ? String(body.reason).trim() : null;
        dispatch.updatedAt = iso();
      }
      const assignment = {
        id: database.nextIds.assignment++, shipmentId, partnerUserId,
        assignedByUserId: current.id, status: "ASSIGNED",
        reason: action === "reassign" ? String(body.reason).trim() : null,
        assignedAt: iso(), updatedAt: iso()
      };
      database.assignments.push(assignment);
      addTrackingEvent(database, shipmentId, current.id, "ASSIGNED", "Shipment assigned to delivery partner", null);
      return respond(dispatchResponse(database, dispatch), 201);
    }

    if (method === "GET" && path === "/api/partner/assignments") {
      const current = requireRole("DELIVERY_PARTNER");
      return respond(database.assignments
        .filter((item) => item.partnerUserId === current.id)
        .sort((a, b) => new Date(b.assignedAt) - new Date(a.assignedAt))
        .map((item) => assignmentResponse(database, item)));
    }

    match = path.match(/^\/api\/partner\/assignments\/(\d+)$/);
    if (method === "GET" && match) {
      const current = requireRole("DELIVERY_PARTNER");
      const assignment = database.assignments.find((item) => item.id === Number(match[1]) && item.partnerUserId === current.id);
      if (!assignment) reject(404, "Assignment was not found.");
      const response = assignmentResponse(database, assignment);
      response.shipment = requireShipment(assignment.shipmentId);
      return respond(response);
    }

    match = path.match(/^\/api\/partner\/assignments\/(\d+)\/(accept|reject)$/);
    if (method === "POST" && match) {
      const current = requireRole("DELIVERY_PARTNER");
      const assignment = database.assignments.find((item) => item.id === Number(match[1]) && item.partnerUserId === current.id);
      if (!assignment || assignment.status !== "ASSIGNED") reject(404, "Pending assignment was not found.");
      const dispatch = getDispatch(assignment.shipmentId);
      if (!dispatch || dispatch.currentPartnerId !== current.id || dispatch.status !== "ASSIGNED") reject(409, "This assignment is no longer active.");
      if (match[2] === "accept") {
        assignment.status = "ACCEPTED";
        dispatch.status = "ACCEPTED";
        assignment.reason = null;
      } else {
        const reason = String(body.reason || "").trim();
        if (!reason) reject(400, "A reason is required to reject an assignment.");
        assignment.status = "REJECTED";
        assignment.reason = reason;
        dispatch.status = "REASSIGNMENT_REQUIRED";
        dispatch.currentPartnerId = null;
        dispatch.lastChangeReason = reason;
      }
      assignment.updatedAt = iso();
      dispatch.updatedAt = iso();
      return respond(assignmentResponse(database, assignment));
    }

    // Tracking timeline and guarded partner status transitions.
    match = path.match(/^\/api\/tracking\/shipments\/(\d+)$/);
    if (method === "GET" && match) {
      const current = requireRole("CUSTOMER", "ADMIN", "DELIVERY_PARTNER");
      const shipment = requireShipmentAccess(match[1], current);
      const events = eventList(database, shipment.id);
      if (!events.some((item) => item.status === "CREATED")) {
        events.unshift({
          id: null, shipmentId: shipment.id, status: "CREATED", actorUserId: shipment.customerId,
          description: "Shipment created", locationLabel: null, latitude: null, longitude: null,
          eventAt: shipment.createdAt, recordedAt: shipment.createdAt
        });
      }
      return respond(events);
    }

    match = path.match(/^\/api\/tracking\/shipments\/(\d+)\/events$/);
    if (method === "POST" && match) {
      const current = requireRole("DELIVERY_PARTNER");
      const shipmentId = Number(match[1]);
      requirePartnerAssignment(shipmentId, current);
      const status = String(body.status || "");
      if (status === "CREATED" || status === "ASSIGNED") reject(400, "A delivery partner cannot set this tracking status.");
      if ((body.latitude == null) !== (body.longitude == null)) reject(400, "Latitude and longitude must be provided together.");
      const events = eventList(database, shipmentId);
      const currentStatus = events.length ? events[events.length - 1].status : "ASSIGNED";
      const allowed = {
        ASSIGNED: ["PICKED_UP"], PICKED_UP: ["IN_TRANSIT"],
        IN_TRANSIT: ["OUT_FOR_DELIVERY", "RETURNED"],
        OUT_FOR_DELIVERY: ["DELIVERED", "DELIVERY_FAILED"],
        DELIVERY_FAILED: ["OUT_FOR_DELIVERY", "RETURNED"],
        CREATED: [], DELIVERED: [], RETURNED: []
      };
      if (!(allowed[currentStatus] || []).includes(status)) reject(409, "Tracking status cannot change from " + currentStatus + " to " + status + ".");
      if (status === "DELIVERED") {
        const challenge = database.otpChallenges[String(shipmentId)];
        if (!challenge || !challenge.verifiedAt || challenge.verifiedByPartnerId !== current.id) reject(409, "A verified delivery OTP is required to complete delivery.");
      }
      const item = addTrackingEvent(database, shipmentId, current.id, status, body.description, body.locationLabel);
      return respond(item, 201);
    }

    // Accountability: delivery OTP, proof metadata, and disputes.
    match = path.match(/^\/api\/accountability\/shipments\/(\d+)\/delivery-otp$/);
    if (method === "POST" && match) {
      const current = requireRole("CUSTOMER");
      const shipment = requireShipmentAccess(match[1], current);
      const key = String(shipment.id);
      const existing = database.otpChallenges[key];
      if (existing && existing.verifiedAt) reject(409, "Delivery code has already been verified.");
      if (existing && new Date(existing.expiresAt).getTime() > Date.now()) reject(409, "An active delivery code already exists.");
      const code = String(Math.floor(Math.random() * 1000000)).padStart(6, "0");
      const expiresAt = new Date(Date.now() + 15 * 60000).toISOString();
      database.otpChallenges[key] = {
        shipmentId: shipment.id, customerId: current.id, code, expiresAt,
        attempts: 0, verifiedAt: null, verifiedByPartnerId: null
      };
      return respond({ shipmentId: shipment.id, code, expiresAt }, 201);
    }

    match = path.match(/^\/api\/accountability\/shipments\/(\d+)\/delivery-otp\/verify$/);
    if (method === "POST" && match) {
      const current = requireRole("DELIVERY_PARTNER");
      const shipmentId = Number(match[1]);
      requirePartnerAssignment(shipmentId, current);
      const challenge = database.otpChallenges[String(shipmentId)];
      if (!challenge) reject(404, "Delivery code was not found.");
      if (challenge.verifiedAt) reject(409, "Delivery code has already been used.");
      if (new Date(challenge.expiresAt).getTime() <= Date.now()) reject(409, "Delivery code has expired.");
      if (challenge.attempts >= 5) reject(409, "Delivery code attempt limit has been reached.");
      if (String(body.code || "") !== challenge.code) {
        challenge.attempts += 1;
        save();
        reject(400, "The delivery code is incorrect.");
      }
      challenge.verifiedAt = iso();
      challenge.verifiedByPartnerId = current.id;
      return respond({ shipmentId, verified: true, verifiedAt: challenge.verifiedAt });
    }

    match = path.match(/^\/api\/accountability\/shipments\/(\d+)\/delivery-otp\/verified$/);
    if (method === "GET" && match) {
      const current = requireRole("DELIVERY_PARTNER");
      const shipmentId = Number(match[1]);
      requirePartnerAssignment(shipmentId, current);
      const challenge = database.otpChallenges[String(shipmentId)];
      if (!challenge) reject(404, "Delivery code was not found.");
      const verified = Boolean(challenge.verifiedAt && challenge.verifiedByPartnerId === current.id);
      return respond({ shipmentId, verified, verifiedAt: verified ? challenge.verifiedAt : null });
    }

    match = path.match(/^\/api\/accountability\/shipments\/(\d+)\/proof$/);
    if (method === "POST" && match) {
      const current = requireRole("DELIVERY_PARTNER");
      const shipmentId = Number(match[1]);
      requirePartnerAssignment(shipmentId, current);
      const challenge = database.otpChallenges[String(shipmentId)];
      if (!challenge || !challenge.verifiedAt || challenge.verifiedByPartnerId !== current.id) reject(409, "A verified delivery code is required before proof is recorded.");
      if (database.proofs.some((item) => item.shipmentId === shipmentId)) reject(409, "Delivery proof has already been recorded.");
      const supported = ["HANDED_TO_RECIPIENT", "LEFT_AT_AUTHORIZED_LOCATION", "RECEIVED_BY_REPRESENTATIVE"];
      if (!supported.includes(String(body.proofType || ""))) reject(400, "Choose a supported proof type.");
      const proof = {
        id: database.nextIds.proof++, shipmentId, partnerUserId: current.id,
        proofType: body.proofType, recipientName: body.recipientName || null,
        notes: body.notes || null, createdAt: iso()
      };
      database.proofs.push(proof);
      return respond(proof, 201);
    }

    match = path.match(/^\/api\/accountability\/shipments\/(\d+)\/disputes$/);
    if (method === "POST" && match) {
      const current = requireRole("CUSTOMER");
      requireShipmentAccess(match[1], current);
      const category = String(body.category || "");
      if (!["DAMAGED", "MISSING", "LATE", "OTHER"].includes(category) || !String(body.description || "").trim()) reject(400, "Select a dispute category and enter a description.");
      const dispute = {
        id: database.nextIds.dispute++, shipmentId: Number(match[1]), customerUserId: current.id,
        category, status: "OPEN", description: String(body.description).trim(),
        resolutionNote: null, resolvedByUserId: null, createdAt: iso(), updatedAt: iso()
      };
      database.disputes.unshift(dispute);
      return respond(dispute, 201);
    }

    if (method === "GET" && path === "/api/accountability/disputes/mine") {
      const current = requireRole("CUSTOMER");
      return respond(paged(database.disputes.filter((item) => item.customerUserId === current.id), url));
    }

    if (method === "GET" && path === "/api/accountability/disputes") {
      requireRole("ADMIN");
      return respond(paged(database.disputes, url));
    }

    match = path.match(/^\/api\/accountability\/disputes\/(\d+)$/);
    if (method === "PATCH" && match) {
      const current = requireRole("ADMIN");
      const dispute = database.disputes.find((item) => item.id === Number(match[1]));
      if (!dispute) reject(404, "Dispute was not found.");
      const status = String(body.status || "");
      if (!["OPEN", "UNDER_INVESTIGATION", "RESOLVED", "REJECTED"].includes(status)) reject(400, "Choose a supported dispute status.");
      if (["RESOLVED", "REJECTED"].includes(dispute.status)) reject(409, "This dispute is already closed.");
      if (["RESOLVED", "REJECTED"].includes(status) && !String(body.resolutionNote || "").trim()) reject(400, "A resolution note is required to close a dispute.");
      dispute.status = status;
      dispute.resolutionNote = body.resolutionNote || null;
      dispute.resolvedByUserId = ["RESOLVED", "REJECTED"].includes(status) ? current.id : null;
      dispute.updatedAt = iso();
      return respond(dispute);
    }

    // Notifications and in-app shipment update fan-out.
    if (method === "GET" && path === "/api/notifications") {
      const current = requireUser();
      const items = database.notifications.filter((item) => item.recipientUserId === current.id)
        .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
      return respond(paged(items, url));
    }

    if (method === "POST" && path === "/api/notifications") {
      const current = requireUser();
      if (!String(body.title || "").trim() || !String(body.message || "").trim()) reject(400, "Notification title and message are required.");
      return respond(createNotification(database, current.id, current.id, body), 201);
    }

    if (method === "POST" && path === "/api/notifications/shipment-updates") {
      const current = requireRole("DELIVERY_PARTNER");
      const shipmentId = Number(body.shipmentId);
      requirePartnerAssignment(shipmentId, current);
      const shipment = requireShipment(shipmentId);
      const latestEvent = eventList(database, shipmentId).at(-1);
      return respond(createNotification(database, shipment.customerId, current.id, {
        type: "SHIPMENT_STATUS", title: "Shipment status updated",
        message: "Shipment " + shipment.trackingNumber + " status is now " + (latestEvent ? latestEvent.status.replaceAll("_", " ") : "updated") + ".",
        resourceType: "SHIPMENT", resourceId: shipmentId,
        sourceEventId: latestEvent ? latestEvent.id : null
      }), 201);
    }

    if (method === "GET" && path === "/api/admin/notifications") {
      requireRole("ADMIN");
      return respond(paged(database.notifications.slice().sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt)), url));
    }

    if (method === "POST" && path === "/api/admin/notifications") {
      const current = requireRole("ADMIN");
      const recipientUserId = Number(body.recipientUserId);
      if (!database.users.some((item) => item.id === recipientUserId)) reject(404, "Recipient identity was not found.");
      if (!String(body.title || "").trim() || !String(body.message || "").trim()) reject(400, "Notification title and message are required.");
      return respond(createNotification(database, recipientUserId, current.id, body), 201);
    }

    match = path.match(/^\/api\/(?:admin\/)?notifications\/(\d+)\/read$/);
    if (method === "PATCH" && match) {
      const current = requireUser();
      const item = database.notifications.find((entry) => entry.id === Number(match[1]));
      if (!item || item.recipientUserId !== current.id) reject(404, "Notification was not found.");
      item.readAt = item.readAt || iso();
      return respond(item);
    }

    reject(404, "The simulation does not implement " + method + " " + path + ".");
  };
}
