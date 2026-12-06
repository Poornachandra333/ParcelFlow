import { useEffect, useState } from "react";
import { Link, Navigate, Route, Routes, useLocation, useNavigate, useParams } from "react-router-dom";
import { api, getErrorMessage } from "../../shared/api";
import { LoginPage, CustomerRegistrationPage } from "../../shared/AuthPages";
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
  { to: "/shipments", label: "My shipments" },
  { to: "/shipments/new", label: "Book a shipment" },
  { to: "/pricing", label: "Get a quote" },
  { to: "/disputes", label: "Disputes" },
  { to: "/notifications", label: "Notifications" },
  { to: "/profile", label: "Profile" },
];

function DashboardPage() {
  const [shipments, setShipments] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [errors, setErrors] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    Promise.allSettled([api.get("/api/shipments"), api.get("/api/notifications?page=0&size=5")])
      .then(([shipmentResult, notificationResult]) => {
        if (!active) return;
        const failures = [];
        if (shipmentResult.status === "fulfilled") setShipments(shipmentResult.value.data);
        else failures.push(getErrorMessage(shipmentResult.reason));
        if (notificationResult.status === "fulfilled") setNotifications(notificationResult.value.data.content || []);
        else failures.push(getErrorMessage(notificationResult.reason));
        setErrors(failures);
      })
      .finally(() => active && setLoading(false));
    return () => { active = false; };
  }, []);

  if (loading) return <LoadingState label="Loading your shipment overview…" />;
  return (
    <>
      <PageHeading title="Your logistics, in one place" description="Book a parcel, follow its progress, and keep delivery details close at hand." />
      {errors.map((error) => <div className="mb-3" key={error}><Notice tone="warning">{error}</Notice></div>)}
      <div className="grid gap-4 sm:grid-cols-3">
        <Panel><p className="text-sm text-slate-500">All shipments</p><p className="mt-2 text-3xl font-bold">{shipments.length}</p></Panel>
        <Panel><p className="text-sm text-slate-500">In progress</p><p className="mt-2 text-3xl font-bold">{shipments.filter((shipment) => shipment.bookingStatus !== "DELIVERED").length}</p></Panel>
        <Panel><p className="text-sm text-slate-500">Unread notifications</p><p className="mt-2 text-3xl font-bold">{notifications.filter((item) => !item.readAt).length}</p></Panel>
      </div>
      <Panel title="Recent shipments" className="mt-6">
        {shipments.length === 0 ? <EmptyState>You have not booked a shipment yet.</EmptyState> : (
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>Tracking number</th><th>Recipient</th><th>Status</th><th>Booked</th><th /></tr></thead>
              <tbody>{shipments.slice(0, 5).map((shipment) => (
                <tr key={shipment.id}>
                  <td className="font-semibold">{shipment.trackingNumber}</td>
                  <td>{shipment.recipientFullName}</td>
                  <td><StatusPill value={shipment.bookingStatus} /></td>
                  <td>{new Date(shipment.createdAt).toLocaleDateString()}</td>
                  <td><Link className="font-semibold text-teal-700" to={`/shipments/${shipment.id}`}>Details</Link></td>
                </tr>
              ))}</tbody>
            </table>
          </div>
        )}
      </Panel>
    </>
  );
}

function ShipmentsPage() {
  const [shipments, setShipments] = useState([]);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get("/api/shipments")
      .then(({ data }) => setShipments(data))
      .catch(setError)
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <LoadingState label="Loading shipments…" />;
  return (
    <>
      <PageHeading title="My shipments" description="Only shipments belonging to your account are shown here." action={<Link className="button-primary" to="/shipments/new">Book shipment</Link>} />
      <ErrorNotice error={error} />
      {!error && shipments.length === 0 ? <EmptyState>No shipments to show. Start with a new booking.</EmptyState> : (
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Tracking number</th><th>Recipient</th><th>Delivery address</th><th>Status</th><th>Created</th><th /></tr></thead>
            <tbody>{shipments.map((shipment) => (
              <tr key={shipment.id}>
                <td className="font-semibold">{shipment.trackingNumber}</td>
                <td>{shipment.recipientFullName}</td>
                <td className="max-w-xs truncate">{shipment.deliveryAddress}</td>
                <td><StatusPill value={shipment.bookingStatus} /></td>
                <td>{new Date(shipment.createdAt).toLocaleDateString()}</td>
                <td><Link className="font-semibold text-teal-700" to={`/shipments/${shipment.id}`}>Open</Link></td>
              </tr>
            ))}</tbody>
          </table>
        </div>
      )}
    </>
  );
}

function NewShipmentPage() {
  const [form, setForm] = useState({
    recipientFullName: "",
    recipientPhoneNumber: "",
    pickupAddress: "",
    deliveryAddress: "",
    packageDescription: "",
    packageWeightKg: "",
  });
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const navigate = useNavigate();

  function update(event) {
    setForm({ ...form, [event.target.name]: event.target.value });
  }

  async function submit(event) {
    event.preventDefault();
    setError(null);
    setBusy(true);
    try {
      const { data: shipment } = await api.post("/api/shipments", {
        ...form,
        packageWeightKg: Number(form.packageWeightKg),
      });
      let notificationWarning = "";
      try {
        await api.post("/api/notifications", {
          type: "SHIPMENT_BOOKED",
          title: "Shipment booked",
          message: `Shipment ${shipment.trackingNumber} is booked and ready for dispatch.`,
          resourceType: "SHIPMENT",
          resourceId: shipment.id,
        });
      } catch (notificationError) {
        notificationWarning = `Shipment booked, but its inbox confirmation was not created: ${getErrorMessage(notificationError)}`;
      }
      navigate(`/shipments/${shipment.id}`, { state: { notificationWarning } });
    } catch (requestError) {
      setError(requestError);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <PageHeading title="Book a shipment" description="Enter the delivery details. Your customer ID is securely taken from your signed-in account." />
      <Panel className="max-w-3xl">
        <ErrorNotice error={error} />
        <form className="mt-1 grid gap-4 sm:grid-cols-2" onSubmit={submit}>
          <Field label="Recipient full name" name="recipientFullName" required maxLength={120} value={form.recipientFullName} onChange={update} />
          <Field label="Recipient phone number" name="recipientPhoneNumber" required maxLength={32} value={form.recipientPhoneNumber} onChange={update} />
          <label className="block sm:col-span-2"><span className="mb-1.5 block text-sm font-medium">Pickup address</span><textarea className="field min-h-24" name="pickupAddress" required maxLength={500} value={form.pickupAddress} onChange={update} /></label>
          <label className="block sm:col-span-2"><span className="mb-1.5 block text-sm font-medium">Delivery address</span><textarea className="field min-h-24" name="deliveryAddress" required maxLength={500} value={form.deliveryAddress} onChange={update} /></label>
          <Field label="Package description" name="packageDescription" required maxLength={500} value={form.packageDescription} onChange={update} />
          <Field label="Package weight (kg)" name="packageWeightKg" type="number" min="0.001" max="99999" step="0.001" required value={form.packageWeightKg} onChange={update} />
          <div className="sm:col-span-2"><Button disabled={busy}>{busy ? "Booking…" : "Create shipment"}</Button></div>
        </form>
      </Panel>
    </>
  );
}

function ShipmentDetailPage() {
  const { id } = useParams();
  const location = useLocation();
  const [shipment, setShipment] = useState(null);
  const [events, setEvents] = useState([]);
  const [error, setError] = useState(null);
  const [trackingError, setTrackingError] = useState(null);
  const [otp, setOtp] = useState(null);
  const [otpError, setOtpError] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    Promise.allSettled([
      api.get(`/api/shipments/${id}`),
      api.get(`/api/tracking/shipments/${id}`),
    ]).then(([shipmentResult, trackingResult]) => {
      if (!active) return;
      if (shipmentResult.status === "fulfilled") setShipment(shipmentResult.value.data);
      else setError(shipmentResult.reason);
      if (trackingResult.status === "fulfilled") setEvents(trackingResult.value.data);
      else setTrackingError(trackingResult.reason);
    }).finally(() => active && setLoading(false));
    return () => { active = false; };
  }, [id]);

  async function requestOtp() {
    setOtpError(null);
    try {
      const { data } = await api.post(`/api/accountability/shipments/${id}/delivery-otp`);
      setOtp(data);
    } catch (requestError) {
      setOtpError(requestError);
    }
  }

  if (loading) return <LoadingState label="Loading shipment details…" />;
  if (error) return <ErrorNotice error={error} />;
  if (!shipment) return null;

  return (
    <>
      <PageHeading title="Shipment details" description={`Tracking number ${shipment.trackingNumber}`} />
      {location.state?.notificationWarning && <div className="mb-4"><Notice tone="warning">{location.state.notificationWarning}</Notice></div>}
      <div className="grid gap-5 lg:grid-cols-[1fr_1.2fr]">
        <Panel title="Booking summary">
          <dl className="grid gap-4 text-sm sm:grid-cols-2">
            <div><dt className="text-slate-500">Booking status</dt><dd className="mt-1"><StatusPill value={shipment.bookingStatus} /></dd></div>
            <div><dt className="text-slate-500">Weight</dt><dd className="mt-1 font-semibold">{shipment.packageWeightKg} kg</dd></div>
            <div><dt className="text-slate-500">Recipient</dt><dd className="mt-1 font-semibold">{shipment.recipientFullName}</dd></div>
            <div><dt className="text-slate-500">Phone</dt><dd className="mt-1">{shipment.recipientPhoneNumber}</dd></div>
            <div className="sm:col-span-2"><dt className="text-slate-500">Pickup</dt><dd className="mt-1">{shipment.pickupAddress}</dd></div>
            <div className="sm:col-span-2"><dt className="text-slate-500">Delivery</dt><dd className="mt-1">{shipment.deliveryAddress}</dd></div>
            <div className="sm:col-span-2"><dt className="text-slate-500">Package</dt><dd className="mt-1">{shipment.packageDescription}</dd></div>
          </dl>
          <div className="mt-5 border-t border-slate-100 pt-4">
            <Button onClick={requestOtp}>Request delivery code</Button>
            <ErrorNotice error={otpError} />
            {otp && <div className="mt-3 rounded-xl border border-amber-300 bg-amber-50 p-4 text-sm text-amber-950">
              <p className="font-semibold">Share this code with your delivery partner</p>
              <p className="my-2 font-mono text-3xl font-bold tracking-[0.3em]">{otp.code}</p>
              <p>Expires {new Date(otp.expiresAt).toLocaleTimeString()}. The code is shown only in this response.</p>
            </div>}
          </div>
        </Panel>
        <Panel title="Tracking timeline">
          <ErrorNotice error={trackingError} />
          {!trackingError && events.length === 0 ? <EmptyState>No tracking events have been recorded yet.</EmptyState> : (
            <ol className="space-y-5">
              {events.map((event, index) => (
                <li key={event.id || `${event.status}-${event.eventAt}-${index}`} className="relative pl-7">
                  {index < events.length - 1 && <span className="absolute bottom-[-18px] left-[7px] top-3 w-px bg-slate-200" />}
                  <span className="absolute left-0 top-1 h-3.5 w-3.5 rounded-full border-2 border-teal-600 bg-white" />
                  <p className="font-semibold">{String(event.status).replaceAll("_", " ")}</p>
                  <p className="mt-1 text-sm text-slate-600">{event.description}</p>
                  {event.locationLabel && <p className="mt-1 text-xs text-slate-500">{event.locationLabel}</p>}
                  <time className="mt-1 block text-xs text-slate-400">{new Date(event.eventAt).toLocaleString()}</time>
                </li>
              ))}
            </ol>
          )}
        </Panel>
      </div>
    </>
  );
}

function PricingPage() {
  const [form, setForm] = useState({ packageWeightKg: "", deliveryZone: "LOCAL", deliverySpeed: "STANDARD" });
  const [quote, setQuote] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    setQuote(null);
    try {
      const { data } = await api.post("/api/pricing/quote", {
        ...form,
        packageWeightKg: Number(form.packageWeightKg),
      });
      setQuote(data);
    } catch (requestError) {
      setError(requestError);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <PageHeading title="Estimate a delivery price" description="Quotes are calculated from package weight, a configured delivery zone, and delivery speed. They are estimates, not bookings." />
      <Panel className="max-w-2xl">
        <form className="grid gap-4 sm:grid-cols-3" onSubmit={submit}>
          <Field label="Weight (kg)" type="number" min="0.001" step="0.001" required value={form.packageWeightKg} onChange={(event) => setForm({ ...form, packageWeightKg: event.target.value })} />
          <SelectField label="Delivery zone" value={form.deliveryZone} onChange={(event) => setForm({ ...form, deliveryZone: event.target.value })}><option>LOCAL</option><option>REGIONAL</option><option>NATIONAL</option></SelectField>
          <SelectField label="Delivery speed" value={form.deliverySpeed} onChange={(event) => setForm({ ...form, deliverySpeed: event.target.value })}><option>STANDARD</option><option>EXPRESS</option></SelectField>
          <div className="sm:col-span-3"><Button disabled={busy}>{busy ? "Calculating…" : "Calculate quote"}</Button></div>
        </form>
        <div className="mt-4"><ErrorNotice error={error} /></div>
        {quote && <div className="mt-6 rounded-xl bg-slate-950 p-5 text-white">
          <p className="text-sm text-slate-300">Estimated total</p>
          <p className="mt-1 text-4xl font-bold">{quote.currency} {quote.totalAmount}</p>
          <p className="mt-3 text-sm text-slate-300">Base {quote.baseCharge} · Weight {quote.weightCharge} · Zone {quote.distanceCharge} · Speed {quote.speedSurcharge}</p>
        </div>}
      </Panel>
    </>
  );
}

function NotificationsPage() {
  const [items, setItems] = useState([]);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);

  function load() {
    setLoading(true);
    api.get("/api/notifications?page=0&size=100")
      .then(({ data }) => setItems(data.content || []))
      .catch(setError)
      .finally(() => setLoading(false));
  }

  useEffect(load, []);

  async function markRead(id) {
    try {
      const { data } = await api.patch(`/api/notifications/${id}/read`);
      setItems((current) => current.map((item) => item.id === id ? data : item));
    } catch (requestError) {
      setError(requestError);
    }
  }

  return (
    <>
      <PageHeading title="Notifications" description="In-app updates attached to your account. Your inbox is private to your user ID." />
      <ErrorNotice error={error} />
      {loading ? <LoadingState /> : items.length === 0 ? <EmptyState>No notifications yet.</EmptyState> : (
        <div className="space-y-3">{items.map((item) => (
          <Panel key={item.id} className={item.readAt ? "opacity-75" : "border-teal-200"}>
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div><p className="font-semibold">{item.title}</p><p className="mt-1 text-sm text-slate-600">{item.message}</p><time className="mt-2 block text-xs text-slate-400">{new Date(item.createdAt).toLocaleString()}</time></div>
              {!item.readAt && <button className="button-secondary" onClick={() => markRead(item.id)}>Mark read</button>}
            </div>
          </Panel>
        ))}</div>
      )}
    </>
  );
}

function DisputesPage() {
  const [shipments, setShipments] = useState([]);
  const [disputes, setDisputes] = useState([]);
  const [shipmentId, setShipmentId] = useState("");
  const [category, setCategory] = useState("DAMAGED");
  const [description, setDescription] = useState("");
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState("");
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      api.get("/api/shipments"),
      api.get("/api/accountability/disputes/mine?page=0&size=100"),
    ]).then(([shipmentResult, disputeResult]) => {
      setShipments(shipmentResult.data);
      setDisputes(disputeResult.data.content || []);
      if (shipmentResult.data.length) setShipmentId(String(shipmentResult.data[0].id));
    }).catch(setError).finally(() => setLoading(false));
  }, []);

  async function submit(event) {
    event.preventDefault();
    setError(null);
    setNotice("");
    try {
      const { data: dispute } = await api.post(`/api/accountability/shipments/${shipmentId}/disputes`, { category, description });
      setDisputes((current) => [dispute, ...current]);
      setDescription("");
      try {
        await api.post("/api/notifications", {
          type: "ACCOUNTABILITY_UPDATE",
          title: "Dispute received",
          message: `We received your ${category.toLowerCase()} report for shipment ${shipmentId}.`,
          resourceType: "DISPUTE",
          resourceId: dispute.id,
        });
      } catch (notificationError) {
        setNotice(`Dispute submitted, but an inbox notification was not created: ${getErrorMessage(notificationError)}`);
      }
    } catch (requestError) {
      setError(requestError);
    }
  }

  if (loading) return <LoadingState label="Loading dispute information…" />;
  return (
    <>
      <PageHeading title="Shipment disputes" description="Report a missing, damaged, late, or other shipment issue. Your reports are visible to administrators for review." />
      <Panel title="Open a dispute" className="max-w-3xl">
        {shipments.length === 0 ? <EmptyState>Book a shipment before opening a dispute.</EmptyState> : (
          <form onSubmit={submit} className="grid gap-4 sm:grid-cols-2">
            <SelectField label="Shipment" value={shipmentId} onChange={(event) => setShipmentId(event.target.value)}>{shipments.map((item) => <option value={item.id} key={item.id}>{item.trackingNumber}</option>)}</SelectField>
            <SelectField label="Issue type" value={category} onChange={(event) => setCategory(event.target.value)}><option>DAMAGED</option><option>MISSING</option><option>LATE</option><option>OTHER</option></SelectField>
            <label className="block sm:col-span-2"><span className="mb-1.5 block text-sm font-medium">What happened?</span><textarea className="field min-h-28" required maxLength={2000} value={description} onChange={(event) => setDescription(event.target.value)} /></label>
            <div className="sm:col-span-2"><Button>Submit dispute</Button></div>
          </form>
        )}
        {notice && <div className="mt-3"><Notice tone="warning">{notice}</Notice></div>}
        <ErrorNotice error={error} />
      </Panel>
      <Panel title="Your open and recent cases" className="mt-6">
        {disputes.length === 0 ? <EmptyState>No disputes have been submitted.</EmptyState> : (
          <div className="table-wrap"><table className="data-table"><thead><tr><th>Case</th><th>Shipment</th><th>Category</th><th>Status</th><th>Created</th></tr></thead>
            <tbody>{disputes.map((item) => <tr key={item.id}><td>#{item.id}</td><td>{item.shipmentId}</td><td>{item.category}</td><td><StatusPill value={item.status} /></td><td>{new Date(item.createdAt).toLocaleDateString()}</td></tr>)}</tbody>
          </table></div>
        )}
      </Panel>
    </>
  );
}

function ProfilePage() {
  const { user } = useAuth();
  return (
    <>
      <PageHeading title="Profile" description="Identity details from the authenticated Identity Service session." />
      <Panel className="max-w-xl">
        <dl className="space-y-4 text-sm">
          <div><dt className="text-slate-500">Full name</dt><dd className="mt-1 font-semibold">{user?.fullName}</dd></div>
          <div><dt className="text-slate-500">Email</dt><dd className="mt-1 font-semibold">{user?.email}</dd></div>
          <div><dt className="text-slate-500">Account role</dt><dd className="mt-1"><StatusPill value={user?.role} /></dd></div>
          <div><dt className="text-slate-500">Account ID</dt><dd className="mt-1 font-mono">{user?.id}</dd></div>
        </dl>
      </Panel>
    </>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage role="CUSTOMER" title="Customer portal" registerLink="/register" />} />
      <Route path="/register" element={<CustomerRegistrationPage />} />
      <Route path="/unauthorized" element={<UnauthorizedPage />} />
      <Route element={<ProtectedRoute roles={["CUSTOMER"]}><PortalLayout title="Customer" links={links} /></ProtectedRoute>}>
        <Route path="/" element={<DashboardPage />} />
        <Route path="/shipments" element={<ShipmentsPage />} />
        <Route path="/shipments/new" element={<NewShipmentPage />} />
        <Route path="/shipments/:id" element={<ShipmentDetailPage />} />
        <Route path="/pricing" element={<PricingPage />} />
        <Route path="/disputes" element={<DisputesPage />} />
        <Route path="/notifications" element={<NotificationsPage />} />
        <Route path="/profile" element={<ProfilePage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
