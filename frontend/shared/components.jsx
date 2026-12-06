import { Link, Navigate, Outlet, useLocation } from "react-router-dom";
import { getErrorMessage } from "./api";
import { useAuth } from "./auth";
import { hasAllowedRole } from "./access";

export function ProtectedRoute({ roles, children }) {
  const { user, loading } = useAuth();
  const location = useLocation();

  if (loading) return <LoadingState label="Checking your session…" />;
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />;
  if (!hasAllowedRole(user.role, roles)) return <Navigate to="/unauthorized" replace />;
  return children;
}

export function PortalLayout({ title, links, children }) {
  const { user, logout } = useAuth();
  return (
    <div className="min-h-screen">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-4 px-5 py-4">
          <Link to="/" className="text-xl font-black tracking-tight text-slate-950">
            Parcel<span className="text-teal-600">Flow</span>
            <span className="ml-3 text-xs font-semibold uppercase tracking-widest text-slate-500">{title}</span>
          </Link>
          <div className="flex items-center gap-4 text-sm">
            <span className="hidden text-slate-600 sm:inline">{user?.fullName}</span>
            <button className="button-secondary px-3 py-2" onClick={logout}>Sign out</button>
          </div>
        </div>
      </header>
      <div className="mx-auto grid max-w-7xl gap-6 px-5 py-7 lg:grid-cols-[220px_1fr]">
        <nav className="flex gap-2 overflow-auto lg:flex-col">
          {links.map((link) => (
            <Link key={link.to} className="nav-link" to={link.to}>{link.label}</Link>
          ))}
        </nav>
        <main className="min-w-0">{children || <Outlet />}</main>
      </div>
    </div>
  );
}

export function PageHeading({ title, description, action }) {
  return (
    <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
      <div>
        <h1 className="text-3xl font-bold tracking-tight text-slate-950">{title}</h1>
        {description && <p className="mt-2 max-w-3xl text-sm text-slate-600">{description}</p>}
      </div>
      {action}
    </div>
  );
}

export function Panel({ title, children, className = "" }) {
  return (
    <section className={`panel ${className}`}>
      {title && <h2 className="mb-4 text-lg font-semibold text-slate-900">{title}</h2>}
      {children}
    </section>
  );
}

export function Field({ label, className = "", ...props }) {
  return (
    <label className={`block ${className}`}>
      <span className="mb-1.5 block text-sm font-medium text-slate-700">{label}</span>
      <input className="field" {...props} />
    </label>
  );
}

export function SelectField({ label, children, className = "", ...props }) {
  return (
    <label className={`block ${className}`}>
      <span className="mb-1.5 block text-sm font-medium text-slate-700">{label}</span>
      <select className="field" {...props}>{children}</select>
    </label>
  );
}

export function Button({ children, className = "", ...props }) {
  return <button className={`button-primary ${className}`} {...props}>{children}</button>;
}

export function Notice({ children, tone = "info" }) {
  const styles = {
    info: "border-sky-200 bg-sky-50 text-sky-900",
    error: "border-rose-200 bg-rose-50 text-rose-800",
    success: "border-emerald-200 bg-emerald-50 text-emerald-900",
    warning: "border-amber-200 bg-amber-50 text-amber-900",
  };
  return <div role={tone === "error" ? "alert" : "status"} className={`rounded-xl border px-4 py-3 text-sm ${styles[tone]}`}>{children}</div>;
}

export function ErrorNotice({ error }) {
  if (!error) return null;
  return <Notice tone="error">{getErrorMessage(error)}</Notice>;
}

export function LoadingState({ label = "Loading…" }) {
  return <div className="rounded-xl border border-slate-200 bg-white px-5 py-8 text-sm text-slate-500">{label}</div>;
}

export function EmptyState({ children }) {
  return <div className="rounded-xl border border-dashed border-slate-300 bg-white px-5 py-8 text-sm text-slate-500">{children}</div>;
}

export function StatusPill({ value }) {
  const tone = value === "DELIVERED" || value === "RESOLVED" || value === "ACCEPTED"
    ? "bg-emerald-100 text-emerald-800"
    : value === "REJECTED" || value === "DELIVERY_FAILED" || value === "CANCELLED"
      ? "bg-rose-100 text-rose-800"
      : "bg-slate-100 text-slate-700";
  return <span className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ${tone}`}>{String(value || "").replaceAll("_", " ")}</span>;
}

export function UnauthorizedPage() {
  return (
    <div className="mx-auto max-w-xl px-5 py-20 text-center">
      <h1 className="text-3xl font-bold">This portal is not available for your role</h1>
      <p className="mt-3 text-slate-600">Sign in with an account assigned to this portal.</p>
      <Link to="/login" className="button-primary mt-6 inline-flex">Return to sign in</Link>
    </div>
  );
}
