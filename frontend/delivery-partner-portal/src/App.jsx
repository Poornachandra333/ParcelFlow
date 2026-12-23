import { useEffect, useMemo, useState } from "react";
import { Link, Navigate, Route, Routes, useNavigate, useParams } from "react-router-dom";
import { api, getErrorMessage } from "../../shared/api";
import { LoginPage, RoleRegistrationPage } from "../../shared/AuthPages";
import { useAuth } from "../../shared/auth";
import {
  Button,
  EmptyState,
  ErrorNotice,
  Field,
  LoadingState,
  Notice,
  PageHeading,
  Panel,
  PortalLayout,
  ProtectedRoute,
  SelectField,
  StatusPill,
  UnauthorizedPage,
} from "../../shared/components";

const links = [
  { to: "/", label: "Overview" },
  { to: "/assignments", label: "My assignments" },
  { to: "/notifications", label: "Notifications" },
  { to: "/profile", label: "Profile" },
];

function usePartnerAssignments() {
  const [assignments, setAssignments] = useState([]);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  function load() {
    setLoading(true);
    api.get("/api/partner/assignments")
      .then(({ data }) => setAssignments(data))
      .catch(setError)
      .finally(() => setLoading(false));
  }
  useEffect(load, []);
  return { assignments, error, loading, load, setAssignments, setError };
}

function PartnerDashboardPage() {
  const { assignments, error, loading } = usePartnerAssignments();
  const [notifications, setNotifications] = useState([]);
  const [notificationError, setNotificationError] = useState(null);
  useEffect(() => {
    api.get("/api/notifications?page=0&size=5")
      .then(({ data }) => setNotifications(data.content || []))
      .catch(setNotificationError);
  }, []);

  if (loading) return <LoadingState label="Loading your assignment board…" />;
  const active = assignments.filter((item) => ["ASSIGNED", "ACCEPTED"].includes(item.assignmentStatus));
  return (
    <>
      <PageHeading title="Delivery partner workspace" description="Review assignments, record shipment milestones, and confirm completed deliveries with the customer's one-time code." />
      <ErrorNotice error={error} />
      <ErrorNotice error={notificationError} />
      <div className="grid gap-4 sm:grid-cols-3">
        <Panel><p className="text-sm text-slate-500">Active assignments</p><p className="mt-2 text-3xl font-bold">{active.length}</p></Panel>
        <Panel><p className="text-sm text-slate-500">Accepted</p><p className="mt-2 text-3xl font-bold">{active.filter((item) => item.assignmentStatus === "ACCEPTED").length}</p></Panel>
        <Panel><p className="text-sm text-slate-500">Unread updates</p><p className="mt-2 text-3xl font-bold">{notifications.filter((item) => !item.readAt).length}</p></Panel>
      </div>
      <Panel title="Current assignments" className="mt-6">
        {active.length === 0 ? <EmptyState>No active shipments are assigned to your account.</EmptyState> : (
          <div className="table-wrap"><table className="data-table"><thead><tr><th>Shipment</th><th>Assignment</th><th>Dispatch</th><th>Assigned</th><th /></tr></thead>
            <tbody>{active.map((item) => <tr key={item.assignmentId}><td>#{item.shipmentId}</td><td><StatusPill value={item.assignmentStatus} /></td><td><StatusPill value={item.dispatchStatus} /></td><td>{new Date(item.assignedAt).toLocaleDateString()}</td><td><Link className="font-semibold text-teal-700" to={`/assignments/${item.assignmentId}`}>Open</Link></td></tr>)}</tbody>
          </table></div>
        )}
      </Panel>
    </>
  );
}

function AssignmentsPage() {
  const { assignments, error, loading, load, setError } = usePartnerAssignments();
  const [notice, setNotice] = useState("");

  async function respond(item, accept) {
    setError(null);
    setNotice("");
    try {
      await api.post(`/api/partner/assignments/${item.assignmentId}/${accept ? "accept" : "reject"}`, accept ? {} : { reason: "Unable to accept this assignment" });
      setNotice(accept ? "Assignment accepted." : "Assignment declined.");
      if (accept) {
        await api.post("/api/notifications", {
          type: "DISPATCH_ASSIGNED",
          title: "Assignment accepted",
          message: `You accepted assignment for shipment ${item.shipmentId}.`,
          resourceType: "SHIPMENT",
          resourceId: item.shipmentId,
        });
      }
      await load();
    } catch (requestError) {
      setError(requestError);
    }
  }

  if (loading) return <LoadingState label="Loading assignments…" />;
  return (
    <>
      <PageHeading title="My assignments" description="Only assignments associated with your verified delivery-partner user ID are returned." />
      {notice && <div className="mb-3"><Notice tone="success">{notice}</Notice></div>}
      <ErrorNotice error={error} />
      {assignments.length === 0 ? <EmptyState>No assignments have been made to you.</EmptyState> : (
        <div className="space-y-3">{assignments.map((item) => (
          <Panel key={item.assignmentId}>
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div><p className="font-semibold">Shipment #{item.shipmentId}</p><p className="mt-1 text-sm text-slate-500">Assigned {new Date(item.assignedAt).toLocaleString()}</p></div>
              <div className="flex items-center gap-2"><StatusPill value={item.assignmentStatus} /><StatusPill value={item.dispatchStatus} /></div>
              <div className="flex gap-2">
                {item.assignmentStatus === "ASSIGNED" && item.dispatchStatus === "ASSIGNED" && <>
                  <button className="button-primary" onClick={() => respond(item, true)}>Accept</button>
                  <button className="button-secondary" onClick={() => respond(item, false)}>Decline</button>
                </>}
                <Link className="button-secondary" to={`/assignments/${item.assignmentId}`}>Details</Link>
              </div>
            </div>
          </Panel>
        ))}
      </div>
      )}
    </>
  );
}

function AssignmentDetailPage() {
  const { assignmentId } = useParams();
  const navigate = useNavigate();
  const [assignment, setAssignment] = useState(null);
  const [shipment, setShipment] = useState(null);
  const [events, setEvents] = useState([]);
  const [error, setError] = useState(null);
  const [otpError, setOtpError] = useState(null);
  const [notice, setNotice] = useState("");
  const [loading, setLoading] = useState(true);
  const [otpCode, setOtpCode] = useState("");
  const [otpVerified, setOtpVerified] = useState(false);
  const [proofType, setProofType] = useState("HANDED_TO_RECIPIENT");
  const [recipientName, setRecipientName] = useState("");
  const [proofRecorded, setProofRecorded] = useState(false);
  const [busy, setBusy] = useState(false);

  async function load() {
    setLoading(true);
    setError(null);
    try {
      const { data: assignmentData } = await api.get(`/api/partner/assignments/${assignmentId}`);
      setAssignment(assignmentData);
      setShipment(assignmentData.shipment);
      const [trackingResult] = await Promise.allSettled([
        api.get(`/api/tracking/shipments/${assignmentData.shipmentId}`),
      ]);
      if (trackingResult.status === "fulfilled") setEvents(trackingResult.value.data);
      else setError(trackingResult.reason);
      if (assignmentData.assignmentStatus === "ACCEPTED") {
        try {
          const verification = await api.get(`/api/accountability/shipments/${assignmentData.shipmentId}/delivery-otp/verified`);
          setOtpVerified(verification.data.verified);
        } catch (verificationError) {
          if (verificationError.response?.status !== 404) throw verificationError;
          setOtpVerified(false);
        }
      }
    } catch (requestError) {
      setError(requestError);
    } finally {
      setLoading(false);
    }
  }
  useEffect(() => { load(); }, [assignmentId]);

  const currentStatus = useMemo(() => events.at(-1)?.status || "ASSIGNED", [events]);
  const nextStatuses = {
    ASSIGNED: ["PICKED_UP"],
    PICKED_UP: ["IN_TRANSIT"],
    IN_TRANSIT: ["OUT_FOR_DELIVERY", "RETURNED"],
    OUT_FOR_DELIVERY: ["DELIVERY_FAILED"],
    DELIVERY_FAILED: ["OUT_FOR_DELIVERY", "RETURNED"],
    DELIVERED: [],
    RETURNED: [],
  }[currentStatus] || [];

  async function updateTracking(status) {
    setBusy(true);
    setError(null);
    setNotice("");
    try {
      await api.post(`/api/tracking/shipments/${assignment.shipmentId}/events`, { status });
      let message = `Shipment status changed to ${status.replaceAll("_", " ")}.`;
      try {
        await api.post("/api/notifications/shipment-updates", { shipmentId: assignment.shipmentId });
        message += " The customer was notified.";
      } catch (notificationError) {
        message += ` Customer notification was not saved: ${getErrorMessage(notificationError)}`;
      }
      setNotice(message);
      await load();
    } catch (requestError) {
      setError(requestError);
    } finally {
      setBusy(false);
    }
  }

  async function verifyCode(event) {
    event.preventDefault();
    setBusy(true);
    setOtpError(null);
    try {
      const { data } = await api.post(`/api/accountability/shipments/${assignment.shipmentId}/delivery-otp/verify`, { code: otpCode });
      setOtpVerified(data.verified);
      setOtpCode("");
      setNotice("Customer delivery code verified. You can now record delivery completion.");
    } catch (requestError) {
      setOtpError(requestError);
    } finally {
      setBusy(false);
    }
  }

  async function submitProof(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await api.post(`/api/accountability/shipments/${assignment.shipmentId}/proof`, {
        proofType,
        recipientName: recipientName || null,
      });
      setProofRecorded(true);
      setNotice("Delivery proof metadata recorded.");
    } catch (requestError) {
      setError(requestError);
    } finally {
      setBusy(false);
    }
  }

  if (loading) return <LoadingState label="Loading assignment details…" />;
  if (error && !assignment) return <ErrorNotice error={error} />;
  if (!assignment) return null;

  return (
    <>
      <PageHeading title={`Shipment #${assignment.shipmentId}`} description="Assignment, tracking updates, delivery verification, and proof metadata." action={<button className="button-secondary" onClick={() => navigate("/assignments")}>Back to assignments</button>} />
      {notice && <div className="mb-3"><Notice tone="success">{notice}</Notice></div>}
      <ErrorNotice error={error} />
      {shipment && <Panel title="Shipment information" className="mb-5">
        <div className="grid gap-3 text-sm sm:grid-cols-2"><p><span className="text-slate-500">Tracking number:</span> <strong>{shipment.trackingNumber}</strong></p><p><span className="text-slate-500">Recipient:</span> <strong>{shipment.recipientFullName}</strong></p><p><span className="text-slate-500">Pickup:</span> {shipment.pickupAddress}</p><p><span className="text-slate-500">Delivery:</span> {shipment.deliveryAddress}</p></div>
      </Panel>}
      <div className="grid gap-5 lg:grid-cols-2">
        <Panel title="Shipment progress">
          <p className="mb-3 text-sm text-slate-600">Current status: <StatusPill value={currentStatus} /></p>
          {assignment.assignmentStatus === "ASSIGNED" && <Notice tone="info">Accept this assignment before updating shipment progress.</Notice>}
          {assignment.assignmentStatus === "ACCEPTED" && <div className="flex flex-wrap gap-2">{nextStatuses.map((status) => <button key={status} className="button-primary" disabled={busy} onClick={() => updateTracking(status)}>{status.replaceAll("_", " ")}</button>)}</div>}
          {currentStatus === "OUT_FOR_DELIVERY" && !otpVerified && <form className="mt-5 border-t border-slate-100 pt-4" onSubmit={verifyCode}>
            <h3 className="font-semibold">Verify the customer's delivery code</h3>
            <p className="mt-1 text-sm text-slate-500">The customer must share the one-time code shown in their shipment details.</p>
            <div className="mt-3 flex flex-wrap items-end gap-3"><Field label="Six-digit code" inputMode="numeric" pattern="[0-9]{6}" maxLength={6} required value={otpCode} onChange={(event) => setOtpCode(event.target.value)} className="max-w-48" /><Button disabled={busy}>Verify code</Button></div>
            <div className="mt-2"><ErrorNotice error={otpError} /></div>
          </form>}
          {currentStatus === "OUT_FOR_DELIVERY" && otpVerified && <div className="mt-4"><Notice tone="success">Delivery code verified. The delivery-complete status is now available.</Notice><button className="button-primary mt-3" disabled={busy} onClick={() => updateTracking("DELIVERED")}>Mark delivered</button></div>}
          <ol className="mt-6 space-y-4 border-t border-slate-100 pt-4">{events.map((event) => <li key={event.id || `${event.status}-${event.eventAt}`}><p className="font-semibold">{event.status.replaceAll("_", " ")}</p><p className="text-xs text-slate-500">{new Date(event.eventAt).toLocaleString()}</p>{event.locationLabel && <p className="text-sm text-slate-600">{event.locationLabel}</p>}</li>)}</ol>
        </Panel>
        <Panel title="Delivery proof">
          {proofRecorded ? <Notice tone="success">Proof metadata is recorded for this shipment.</Notice> : currentStatus !== "DELIVERED" ? <Notice tone="info">Delivery proof can be recorded after the OTP-verified delivery status is saved.</Notice> : (
            <form onSubmit={submitProof} className="space-y-4">
              <SelectField label="Proof type" value={proofType} onChange={(event) => setProofType(event.target.value)}><option>HANDED_TO_RECIPIENT</option><option>LEFT_AT_AUTHORIZED_LOCATION</option><option>RECEIVED_BY_REPRESENTATIVE</option></SelectField>
              <Field label="Recipient or representative name" maxLength={150} value={recipientName} onChange={(event) => setRecipientName(event.target.value)} />
              <Button disabled={busy}>Record proof metadata</Button>
            </form>
          )}
        </Panel>
      </div>
    </>
  );
}

function NotificationsPage() {
  const [items, setItems] = useState([]);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  useEffect(() => {
    api.get("/api/notifications?page=0&size=100").then(({ data }) => setItems(data.content || [])).catch(setError).finally(() => setLoading(false));
  }, []);
  async function markRead(id) {
    try {
      const { data } = await api.patch(`/api/notifications/${id}/read`);
      setItems((current) => current.map((item) => item.id === id ? data : item));
    } catch (requestError) { setError(requestError); }
  }
  if (loading) return <LoadingState />;
  return <><PageHeading title="Notifications" description="Assignment and operational updates saved to your private in-app inbox." /><ErrorNotice error={error} />{items.length === 0 ? <EmptyState>No notifications yet.</EmptyState> : <div className="space-y-3">{items.map((item) => <Panel key={item.id}><div className="flex flex-wrap justify-between gap-3"><div><p className="font-semibold">{item.title}</p><p className="mt-1 text-sm text-slate-600">{item.message}</p><p className="mt-2 text-xs text-slate-400">{new Date(item.createdAt).toLocaleString()}</p></div>{!item.readAt && <button className="button-secondary" onClick={() => markRead(item.id)}>Mark read</button>}</div></Panel>)}</div>}</>;
}

function ProfilePage() {
  const { user } = useAuth();
  return <><PageHeading title="Partner profile" description="Identity credentials and role are managed by the Identity Service." /><Panel className="max-w-xl"><dl className="space-y-4 text-sm"><div><dt className="text-slate-500">Name</dt><dd className="mt-1 font-semibold">{user?.fullName}</dd></div><div><dt className="text-slate-500">Email</dt><dd className="mt-1">{user?.email}</dd></div><div><dt className="text-slate-500">Role</dt><dd className="mt-1"><StatusPill value={user?.role} /></dd></div><div><dt className="text-slate-500">Partner user ID</dt><dd className="mt-1 font-mono">{user?.id}</dd></div></dl></Panel></>;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage role="DELIVERY_PARTNER" title="Delivery partner portal" registerLink="/register" registerLabel="Create a delivery partner account" />} />
      <Route path="/register" element={<RoleRegistrationPage role="DELIVERY_PARTNER" />} />
      <Route path="/unauthorized" element={<UnauthorizedPage />} />
      <Route element={<ProtectedRoute roles={["DELIVERY_PARTNER"]}><PortalLayout title="Partner" links={links} /></ProtectedRoute>}>
        <Route path="/" element={<PartnerDashboardPage />} />
        <Route path="/assignments" element={<AssignmentsPage />} />
        <Route path="/assignments/:assignmentId" element={<AssignmentDetailPage />} />
        <Route path="/notifications" element={<NotificationsPage />} />
        <Route path="/profile" element={<ProfilePage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
