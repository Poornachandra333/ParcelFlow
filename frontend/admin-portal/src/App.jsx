import { useEffect, useState } from "react";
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
  { to: "/shipments", label: "Shipments" },
  { to: "/dispatch", label: "Dispatch" },
  { to: "/partners", label: "Delivery partners" },
  { to: "/disputes", label: "Disputes" },
  { to: "/notifications", label: "Notifications" },
  { to: "/profile", label: "Profile" },
];

function AdminDashboardPage() {
  const [summary, setSummary] = useState({});
  const [errors, setErrors] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    Promise.allSettled([
      api.get("/api/admin/shipments"),
      api.get("/api/admin/dispatch"),
      api.get("/api/admin/partners"),
      api.get("/api/accountability/disputes?page=0&size=100"),
      api.get("/api/admin/notifications?page=0&size=5"),
    ]).then((results) => {
      if (!active) return;
      const failures = [];
      const keys = ["shipments", "dispatches", "partners", "disputes", "notifications"];
      const values = {};
      results.forEach((result, index) => {
        if (result.status === "fulfilled") {
          values[keys[index]] = result.value.data.content || result.value.data;
        } else failures.push(`${keys[index]}: ${getErrorMessage(result.reason)}`);
      });
      setSummary(values);
      setErrors(failures);
    }).finally(() => active && setLoading(false));
    return () => { active = false; };
  }, []);

  if (loading) return <LoadingState label="Loading operations overview…" />;
  const cards = [
    ["Shipments", summary.shipments?.length],
    ["Dispatch records", summary.dispatches?.length],
    ["Partner profiles", summary.partners?.length],
    ["Open disputes", summary.disputes?.filter((item) => item.status === "OPEN").length],
  ];
  return (
    <>
      <PageHeading title="Operations overview" description="Review shipment volume, dispatch assignment, partner onboarding, and customer accountability cases." />
      {errors.map((error) => <div className="mb-3" key={error}><Notice tone="warning">{error}</Notice></div>)}
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {cards.map(([label, value]) => <Panel key={label}><p className="text-sm text-slate-500">{label}</p><p className="mt-2 text-3xl font-bold">{value ?? "—"}</p></Panel>)}
      </div>
      <Panel title="Recent shipments" className="mt-6">
        {!summary.shipments?.length ? <EmptyState>No shipments are available.</EmptyState> : (
          <div className="table-wrap"><table className="data-table"><thead><tr><th>Tracking number</th><th>Customer</th><th>Recipient</th><th>Booked</th></tr></thead>
            <tbody>{summary.shipments.slice(0, 6).map((shipment) => <tr key={shipment.id}><td className="font-semibold">{shipment.trackingNumber}</td><td>{shipment.customerId}</td><td>{shipment.recipientFullName}</td><td>{new Date(shipment.createdAt).toLocaleDateString()}</td></tr>)}</tbody>
          </table></div>
        )}
      </Panel>
    </>
  );
}

function AdminShipmentsPage() {
  const [shipments, setShipments] = useState([]);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  useEffect(() => {
    api.get("/api/admin/shipments").then(({ data }) => setShipments(data)).catch(setError).finally(() => setLoading(false));
  }, []);
  if (loading) return <LoadingState label="Loading all shipments…" />;
  return (
    <>
      <PageHeading title="All shipments" description="Administrative access to shipment records across customers." />
      <ErrorNotice error={error} />
      {!error && shipments.length === 0 ? <EmptyState>No shipments are available.</EmptyState> : (
        <div className="table-wrap"><table className="data-table"><thead><tr><th>ID</th><th>Tracking</th><th>Customer ID</th><th>Recipient</th><th>Pickup</th><th>Delivery</th><th>Booked</th></tr></thead>
          <tbody>{shipments.map((item) => <tr key={item.id}><td>{item.id}</td><td className="font-semibold">{item.trackingNumber}</td><td>{item.customerId}</td><td>{item.recipientFullName}</td><td className="max-w-xs truncate">{item.pickupAddress}</td><td className="max-w-xs truncate">{item.deliveryAddress}</td><td>{new Date(item.createdAt).toLocaleDateString()}</td></tr>)}</tbody>
        </table></div>
      )}
    </>
  );
}

function PartnersPage() {
  const [partners, setPartners] = useState([]);
  const [identityUserId, setIdentityUserId] = useState("");
  const [rejectionReason, setRejectionReason] = useState("");
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState("");
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  function load() {
    api.get("/api/admin/partners").then(({ data }) => setPartners(data)).catch(setError).finally(() => setLoading(false));
  }
  useEffect(load, []);

  async function register(event) {
    event.preventDefault();
    setError(null);
    setNotice("");
    try {
      await api.post("/api/admin/partners", { identityUserId: Number(identityUserId) });
      setIdentityUserId("");
      setNotice("Existing delivery-partner identity added for verification.");
      setLoading(true);
      load();
    } catch (requestError) {
      setError(requestError);
    }
  }

  async function action(path, body) {
    setError(null);
    setNotice("");
    try {
      await api.post(path, body || {});
      setNotice("Partner record updated.");
      load();
    } catch (requestError) {
      setError(requestError);
    }
  }

  if (loading) return <LoadingState label="Loading partner profiles…" />;
  return (
    <>
      <PageHeading title="Delivery partners" description="New delivery-partner signups appear below automatically as pending applications. Verify a partner before assigning shipments." />
      <Panel title="Add existing identity" className="max-w-2xl">
        <form className="flex flex-wrap items-end gap-3" onSubmit={register}>
          <Field label="Identity user ID" type="number" min="1" required value={identityUserId} onChange={(event) => setIdentityUserId(event.target.value)} className="min-w-52 flex-1" />
          <Button>Add partner</Button>
        </form>
      </Panel>
      {notice && <div className="mt-4"><Notice tone="success">{notice}</Notice></div>}
      <div className="mt-3"><ErrorNotice error={error} /></div>
      <Panel title="Partner applications" className="mt-5">
        {partners.length === 0 ? <EmptyState>No partner profiles are registered.</EmptyState> : (
          <div className="table-wrap"><table className="data-table"><thead><tr><th>User</th><th>Name</th><th>Verification</th><th>Active</th><th>Actions</th></tr></thead>
            <tbody>{partners.map((partner) => <tr key={partner.identityUserId}>
              <td>{partner.identityUserId}</td><td>{partner.displayName}</td><td><StatusPill value={partner.verificationStatus} /></td><td>{partner.active ? "Yes" : "No"}</td>
              <td><div className="flex flex-wrap gap-2">
                {partner.verificationStatus === "PENDING" && <button className="button-secondary" onClick={() => action(`/api/admin/partners/${partner.identityUserId}/verify`)}>Verify</button>}
                {partner.verificationStatus === "PENDING" && <button className="button-secondary" onClick={() => action(`/api/admin/partners/${partner.identityUserId}/reject`, { reason: rejectionReason || "Does not meet current onboarding requirements" })}>Reject</button>}
                {partner.verificationStatus === "VERIFIED" && <button className="button-secondary" onClick={() => action(`/api/admin/partners/${partner.identityUserId}/${partner.active ? "deactivate" : "activate"}`)}>{partner.active ? "Deactivate" : "Activate"}</button>}
              </div></td>
            </tr>)}</tbody>
          </table></div>
        )}
        {partners.some((partner) => partner.verificationStatus === "PENDING") && <label className="mt-4 block max-w-xl"><span className="mb-1.5 block text-sm font-medium">Rejection reason</span><input className="field" maxLength={500} value={rejectionReason} onChange={(event) => setRejectionReason(event.target.value)} /></label>}
      </Panel>
    </>
  );
}

function DispatchPage() {
  const [shipments, setShipments] = useState([]);
  const [dispatches, setDispatches] = useState([]);
  const [partners, setPartners] = useState([]);
  const [shipmentId, setShipmentId] = useState("");
  const [partnerUserId, setPartnerUserId] = useState("");
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState("");
  const [loading, setLoading] = useState(true);

  async function load() {
    setLoading(true);
    const results = await Promise.allSettled([
      api.get("/api/admin/shipments"),
      api.get("/api/admin/dispatch"),
      api.get("/api/admin/partners"),
    ]);
    const failures = results.filter((item) => item.status === "rejected").map((item) => getErrorMessage(item.reason));
    if (results[0].status === "fulfilled") setShipments(results[0].value.data);
    if (results[1].status === "fulfilled") setDispatches(results[1].value.data);
    if (results[2].status === "fulfilled") setPartners(results[2].value.data);
    if (failures.length) setError(new Error(failures.join(" ")));
    setLoading(false);
  }
  useEffect(() => { load(); }, []);

  async function assign(event) {
    event.preventDefault();
    setError(null);
    setNotice("");
    try {
      const { data: dispatch } = await api.post(`/api/admin/dispatch/${shipmentId}/assign`, { partnerUserId: Number(partnerUserId) });
      let warning = "Shipment assigned.";
      const partner = partners.find((item) => item.identityUserId === Number(partnerUserId));
      if (partner) {
        try {
          await api.post("/api/admin/notifications", {
            recipientUserId: Number(partnerUserId),
            type: "DISPATCH_ASSIGNED",
            title: "New shipment assignment",
            message: `Shipment ${dispatch.shipmentId} has been assigned to you.`,
            resourceType: "SHIPMENT",
            resourceId: dispatch.shipmentId,
          });
          warning = "Shipment assigned and partner notified in-app.";
        } catch (notificationError) {
          warning = `Shipment assigned, but partner notification failed: ${getErrorMessage(notificationError)}`;
        }
      }
      setNotice(warning);
      await load();
    } catch (requestError) {
      setError(requestError);
    }
  }

  if (loading) return <LoadingState label="Loading dispatch operations…" />;
  const availablePartners = partners.filter((partner) => partner.verificationStatus === "VERIFIED" && partner.active);
  return (
    <>
      <PageHeading title="Dispatch management" description="Assign eligible, verified delivery partners to booked shipments." />
      {notice && <div className="mb-3"><Notice tone="success">{notice}</Notice></div>}
      <ErrorNotice error={error} />
      <Panel title="Assign a shipment" className="max-w-3xl">
        <form onSubmit={assign} className="grid gap-4 sm:grid-cols-3">
          <SelectField label="Shipment" required value={shipmentId} onChange={(event) => setShipmentId(event.target.value)}>
            <option value="">Select shipment</option>
            {shipments.filter((item) => !dispatches.some((dispatch) => dispatch.shipmentId === item.id && dispatch.status !== "CANCELLED")).map((item) => <option key={item.id} value={item.id}>{item.trackingNumber} · #{item.id}</option>)}
          </SelectField>
          <SelectField label="Verified partner" required value={partnerUserId} onChange={(event) => setPartnerUserId(event.target.value)}>
            <option value="">Select partner</option>{availablePartners.map((item) => <option key={item.identityUserId} value={item.identityUserId}>{item.displayName} · #{item.identityUserId}</option>)}
          </SelectField>
          <div className="self-end"><Button disabled={!shipmentId || !partnerUserId}>Assign</Button></div>
        </form>
        {availablePartners.length === 0 && <p className="mt-3 text-sm text-amber-800">No active verified partners are available.</p>}
      </Panel>
      <Panel title="Dispatch records" className="mt-5">
        {dispatches.length === 0 ? <EmptyState>No dispatches have been created.</EmptyState> : (
          <div className="table-wrap"><table className="data-table"><thead><tr><th>Shipment</th><th>Status</th><th>Partner user</th><th>Created</th><th>History</th><th>Cancel</th></tr></thead>
            <tbody>{dispatches.map((item) => <tr key={item.id}><td>#{item.shipmentId}</td><td><StatusPill value={item.status} /></td><td>{item.currentPartnerId || "—"}</td><td>{new Date(item.createdAt).toLocaleDateString()}</td><td><Link className="font-semibold text-teal-700" to={`/dispatch/${item.shipmentId}`}>View history</Link></td><td>{item.status !== "CANCELLED" && <button className="button-secondary" onClick={async () => { try { await api.post(`/api/admin/dispatch/${item.shipmentId}/cancel`, { reason: "Cancelled by operations administrator" }); await load(); } catch (requestError) { setError(requestError); } }}>Cancel</button>}</td></tr>)}</tbody>
          </table></div>
        )}
      </Panel>
    </>
  );
}

function DispatchHistoryPage() {
  const { shipmentId } = useParams();
  const [dispatch, setDispatch] = useState(null);
  const [history, setHistory] = useState([]);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  useEffect(() => {
    Promise.all([api.get(`/api/admin/dispatch/${shipmentId}`), api.get(`/api/admin/dispatch/${shipmentId}/history`)])
      .then(([record, assignments]) => { setDispatch(record.data); setHistory(assignments.data); })
      .catch(setError)
      .finally(() => setLoading(false));
  }, [shipmentId]);
  if (loading) return <LoadingState label="Loading assignment history…" />;
  return (
    <>
      <PageHeading title={`Dispatch for shipment #${shipmentId}`} description="Assignment attempts are retained as an operational history." />
      <ErrorNotice error={error} />
      {dispatch && <Panel title="Current dispatch"><p>Status: <StatusPill value={dispatch.status} /></p><p className="mt-2 text-sm text-slate-600">Current partner user ID: {dispatch.currentPartnerId || "Unassigned"}</p></Panel>}
      <Panel title="Assignment history" className="mt-5">
        {history.length === 0 ? <EmptyState>No assignment attempts were recorded.</EmptyState> : <div className="table-wrap"><table className="data-table"><thead><tr><th>Assignment</th><th>Partner</th><th>Assigned by</th><th>Status</th><th>Reason</th><th>Assigned</th></tr></thead>
          <tbody>{history.map((item) => <tr key={item.assignmentId}><td>{item.assignmentId}</td><td>{item.partnerUserId}</td><td>{item.assignedByUserId}</td><td><StatusPill value={item.status} /></td><td>{item.reason || "—"}</td><td>{new Date(item.assignedAt).toLocaleString()}</td></tr>)}</tbody>
        </table></div>}
      </Panel>
    </>
  );
}

function DisputesPage() {
  const [disputes, setDisputes] = useState([]);
  const [notes, setNotes] = useState({});
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  function load() {
    api.get("/api/accountability/disputes?page=0&size=100").then(({ data }) => setDisputes(data.content || [])).catch(setError).finally(() => setLoading(false));
  }
  useEffect(load, []);

  async function update(item, status) {
    setError(null);
    try {
      const { data } = await api.patch(`/api/accountability/disputes/${item.id}`, {
        status,
        resolutionNote: notes[item.id] || (status === "UNDER_INVESTIGATION" ? "" : undefined),
      });
      setDisputes((current) => current.map((dispute) => dispute.id === item.id ? data : dispute));
    } catch (requestError) {
      setError(requestError);
    }
  }

  if (loading) return <LoadingState label="Loading shipment disputes…" />;
  return (
    <>
      <PageHeading title="Accountability cases" description="Review customer disputes and record an auditable investigation outcome." />
      <ErrorNotice error={error} />
      {disputes.length === 0 ? <EmptyState>No disputes have been filed.</EmptyState> : (
        <div className="space-y-4">{disputes.map((item) => (
          <Panel key={item.id}>
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div><p className="font-semibold">Case #{item.id} · Shipment #{item.shipmentId}</p><p className="mt-1 text-sm text-slate-500">Customer #{item.customerUserId} · {item.category} · {new Date(item.createdAt).toLocaleString()}</p></div>
              <StatusPill value={item.status} />
            </div>
            <p className="mt-4 whitespace-pre-wrap text-sm text-slate-700">{item.description}</p>
            {item.resolutionNote && <p className="mt-3 rounded-lg bg-slate-50 p-3 text-sm">{item.resolutionNote}</p>}
            {!["RESOLVED", "REJECTED"].includes(item.status) && <div className="mt-4 flex flex-wrap items-end gap-2">
              <Field label="Resolution note" value={notes[item.id] || ""} onChange={(event) => setNotes({ ...notes, [item.id]: event.target.value })} maxLength={1000} className="min-w-64 flex-1" />
              {item.status === "OPEN" && <button className="button-secondary" onClick={() => update(item, "UNDER_INVESTIGATION")}>Start investigation</button>}
              <button className="button-primary" onClick={() => update(item, "RESOLVED")}>Resolve</button>
              <button className="button-secondary" onClick={() => update(item, "REJECTED")}>Reject</button>
            </div>}
          </Panel>
        ))}</div>
      )}
    </>
  );
}

function NotificationsPage() {
  const [items, setItems] = useState([]);
  const [recipientUserId, setRecipientUserId] = useState("");
  const [title, setTitle] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState("");
  const [loading, setLoading] = useState(true);
  function load() {
    api.get("/api/admin/notifications?page=0&size=100").then(({ data }) => setItems(data.content || [])).catch(setError).finally(() => setLoading(false));
  }
  useEffect(load, []);
  async function send(event) {
    event.preventDefault();
    setError(null);
    setNotice("");
    try {
      const { data } = await api.post("/api/admin/notifications", {
        recipientUserId: Number(recipientUserId),
        type: "GENERAL",
        title,
        message,
      });
      setItems((current) => [data, ...current]);
      setTitle("");
      setMessage("");
      setNotice("Notification created in the recipient’s in-app inbox.");
    } catch (requestError) {
      setError(requestError);
    }
  }
  if (loading) return <LoadingState label="Loading notification records…" />;
  return (
    <>
      <PageHeading title="User notifications" description="Administrators can send an in-app message to an existing identity. External email and SMS delivery are not configured." />
      <Panel title="Send a notification" className="max-w-3xl">
        <form onSubmit={send} className="grid gap-4 sm:grid-cols-2">
          <Field label="Recipient identity ID" type="number" min="1" required value={recipientUserId} onChange={(event) => setRecipientUserId(event.target.value)} />
          <Field label="Title" maxLength={120} required value={title} onChange={(event) => setTitle(event.target.value)} />
          <label className="block sm:col-span-2"><span className="mb-1.5 block text-sm font-medium">Message</span><textarea className="field min-h-24" required maxLength={1000} value={message} onChange={(event) => setMessage(event.target.value)} /></label>
          <div className="sm:col-span-2"><Button>Send in-app message</Button></div>
        </form>
        {notice && <div className="mt-3"><Notice tone="success">{notice}</Notice></div>}
        <ErrorNotice error={error} />
      </Panel>
      <Panel title="Recent notifications" className="mt-5">
        {items.length === 0 ? <EmptyState>No notifications have been created.</EmptyState> : <div className="table-wrap"><table className="data-table"><thead><tr><th>Recipient</th><th>Type</th><th>Title</th><th>Created</th><th>Read</th></tr></thead>
          <tbody>{items.map((item) => <tr key={item.id}><td>{item.recipientUserId}</td><td>{item.type}</td><td>{item.title}</td><td>{new Date(item.createdAt).toLocaleString()}</td><td>{item.readAt ? "Yes" : "No"}</td></tr>)}</tbody>
        </table></div>}
      </Panel>
    </>
  );
}

function ProfilePage() {
  const { user } = useAuth();
  return <><PageHeading title="Administrator profile" /><Panel className="max-w-xl"><dl className="space-y-4 text-sm"><div><dt className="text-slate-500">Name</dt><dd className="mt-1 font-semibold">{user?.fullName}</dd></div><div><dt className="text-slate-500">Email</dt><dd className="mt-1">{user?.email}</dd></div><div><dt className="text-slate-500">Role</dt><dd className="mt-1"><StatusPill value={user?.role} /></dd></div><div><dt className="text-slate-500">Identity ID</dt><dd className="mt-1 font-mono">{user?.id}</dd></div></dl></Panel></>;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage role="ADMIN" title="Operations administration" registerLink="/register" registerLabel="Create an admin account" />} />
      <Route path="/register" element={<RoleRegistrationPage role="ADMIN" />} />
      <Route path="/unauthorized" element={<UnauthorizedPage />} />
      <Route element={<ProtectedRoute roles={["ADMIN"]}><PortalLayout title="Admin" links={links} /></ProtectedRoute>}>
        <Route path="/" element={<AdminDashboardPage />} />
        <Route path="/shipments" element={<AdminShipmentsPage />} />
        <Route path="/dispatch" element={<DispatchPage />} />
        <Route path="/dispatch/:shipmentId" element={<DispatchHistoryPage />} />
        <Route path="/partners" element={<PartnersPage />} />
        <Route path="/disputes" element={<DisputesPage />} />
        <Route path="/notifications" element={<NotificationsPage />} />
        <Route path="/profile" element={<ProfilePage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
