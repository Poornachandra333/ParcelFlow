import { useState } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router-dom";
import { api, getErrorMessage } from "./api";
import { useAuth } from "./auth";

export function LoginPage({ role, title, registerLink, registerLabel = "a customer account" }) {
  const { user, login, logout } = useAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();

  if (user?.role === role) return <Navigate to={location.state?.from?.pathname || "/"} replace />;

  async function submit(event) {
    event.preventDefault();
    setError("");
    setBusy(true);
    try {
      const profile = await login(email, password);
      if (profile.role !== role) {
        logout();
        setError(`This account does not have the ${role.replaceAll("_", " ")} role.`);
        return;
      }
      navigate(location.state?.from?.pathname || "/", { replace: true });
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-5 py-12">
      <div className="w-full max-w-md">
        <Link to="/" className="text-2xl font-black text-slate-950">Parcel<span className="text-teal-600">Flow</span></Link>
        <div className="panel mt-6">
          <p className="text-xs font-bold uppercase tracking-[0.2em] text-teal-700">{title}</p>
          <h1 className="mt-2 text-2xl font-bold">Sign in</h1>
          <p className="mt-2 text-sm text-slate-500">Use your ParcelFlow account credentials.</p>
          {error && <div role="alert" className="mt-4 rounded-lg border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
          <form onSubmit={submit} className="mt-6 space-y-4">
            <label className="block">
              <span className="mb-1.5 block text-sm font-medium">Email</span>
              <input className="field" type="email" autoComplete="username" required value={email} onChange={(event) => setEmail(event.target.value)} />
            </label>
            <label className="block">
              <span className="mb-1.5 block text-sm font-medium">Password</span>
              <input className="field" type="password" autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} />
            </label>
            <button className="button-primary w-full" disabled={busy}>{busy ? "Signing in…" : "Sign in"}</button>
          </form>
          {registerLink && <p className="mt-5 text-center text-sm text-slate-600">New to ParcelFlow? <Link className="font-semibold text-teal-700" to={registerLink}>{registerLabel}</Link></p>}
        </div>
      </div>
    </div>
  );
}

export function CustomerRegistrationPage() {
  const { user, register } = useAuth();
  const [form, setForm] = useState({ fullName: "", email: "", password: "" });
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [busy, setBusy] = useState(false);

  if (user) return <Navigate to="/" replace />;

  async function submit(event) {
    event.preventDefault();
    setError("");
    setSuccess("");
    setBusy(true);
    try {
      await register(form.fullName, form.email, form.password);
      setSuccess("Account created. You can now sign in.");
      setForm({ fullName: "", email: "", password: "" });
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-5 py-12">
      <div className="w-full max-w-md">
        <Link to="/login" className="text-2xl font-black text-slate-950">Parcel<span className="text-teal-600">Flow</span></Link>
        <div className="panel mt-6">
          <h1 className="text-2xl font-bold">Create your customer account</h1>
          <p className="mt-2 text-sm text-slate-500">Customer accounts are created with the CUSTOMER role.</p>
          {error && <div role="alert" className="mt-4 rounded-lg border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
          {success && <div role="status" className="mt-4 rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-900">{success}</div>}
          <form onSubmit={submit} className="mt-6 space-y-4">
            <label className="block"><span className="mb-1.5 block text-sm font-medium">Full name</span><input className="field" required maxLength={120} value={form.fullName} onChange={(event) => setForm({ ...form, fullName: event.target.value })} /></label>
            <label className="block"><span className="mb-1.5 block text-sm font-medium">Email</span><input className="field" type="email" required autoComplete="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} /></label>
            <label className="block"><span className="mb-1.5 block text-sm font-medium">Password</span><input className="field" type="password" required minLength={12} maxLength={72} autoComplete="new-password" value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} /></label>
            <button className="button-primary w-full" disabled={busy}>{busy ? "Creating account…" : "Create account"}</button>
          </form>
          <p className="mt-5 text-center text-sm text-slate-600">Already registered? <Link className="font-semibold text-teal-700" to="/login">Sign in</Link></p>
        </div>
      </div>
    </div>
  );
}


export function RoleRegistrationPage({ role }) {
  const { user, register } = useAuth();
  const [form, setForm] = useState({ fullName: "", email: "", password: "" });
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [busy, setBusy] = useState(false);

  const roleLabel = role === "ADMIN" ? "administrator" : "delivery partner";
  const roleTitle = role === "ADMIN" ? "administrator account" : "delivery partner account";
  const successMessage = role === "ADMIN"
    ? "Administrator account created. You can now sign in to the Admin workspace."
    : "Delivery partner account created. Your application is now pending Admin verification. You can sign in, and an administrator must verify your profile before assigning shipments.";

  if (user?.role === role) return <Navigate to="/" replace />;

  async function submit(event) {
    event.preventDefault();
    setError("");
    setSuccess("");
    setBusy(true);
    try {
      await register(form.fullName, form.email, form.password, role);
      setSuccess(successMessage);
      setForm({ fullName: "", email: "", password: "" });
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-5 py-12">
      <div className="w-full max-w-md">
        <Link to="/login" className="text-2xl font-black text-slate-950">Parcel<span className="text-teal-600">Flow</span></Link>
        <div className="panel mt-6">
          <p className="text-xs font-bold uppercase tracking-[0.2em] text-teal-700">{roleLabel} registration</p>
          <h1 className="mt-2 text-2xl font-bold">Create your {roleTitle}</h1>
          <p className="mt-2 text-sm text-slate-500">
            {role === "ADMIN"
              ? "Create an administrator identity for the ParcelFlow operations workspace."
              : "Create your delivery-partner identity. New applications are added to the Admin verification queue automatically."}
          </p>
          {role === "DELIVERY_PARTNER" && (
            <div className="mt-4 rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900">
              Your account will start as Pending. An administrator must verify and activate it before it can receive dispatch assignments.
            </div>
          )}
          {error && <div role="alert" className="mt-4 rounded-lg border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
          {success && <div role="status" className="mt-4 rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-900">{success}</div>}
          <form onSubmit={submit} className="mt-6 space-y-4">
            <label className="block">
              <span className="mb-1.5 block text-sm font-medium">Full name</span>
              <input className="field" required maxLength={120} autoComplete="name" value={form.fullName} onChange={(event) => setForm({ ...form, fullName: event.target.value })} />
            </label>
            <label className="block">
              <span className="mb-1.5 block text-sm font-medium">Email</span>
              <input className="field" type="email" required autoComplete="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} />
            </label>
            <label className="block">
              <span className="mb-1.5 block text-sm font-medium">Password</span>
              <input className="field" type="password" required minLength={12} maxLength={72} autoComplete="new-password" value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} />
              <span className="mt-1 block text-xs text-slate-500">Use 12–72 characters.</span>
            </label>
            <button className="button-primary w-full" disabled={busy}>{busy ? "Creating account…" : "Create account"}</button>
          </form>
          <p className="mt-5 text-center text-sm text-slate-600">Already registered? <Link className="font-semibold text-teal-700" to="/login">Sign in</Link></p>
        </div>
      </div>
    </div>
  );
}
