import React, { useState } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { useAuth } from "../auth";

export function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState("admin");
  const [password, setPassword] = useState("ChangeMe!123");
  const [err, setErr] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  if (user) return <Navigate to="/" replace />;

  const submit = async (e: React.FormEvent) => {
    e.preventDefault(); setErr(null); setBusy(true);
    try { await login(username, password); navigate("/"); }
    catch (e: any) { setErr(e.message || "Login failed"); }
    finally { setBusy(false); }
  };

  return (
    <div className="login-page">
      <div className="login-panel">
        <div className="login-brand"><div className="brand-mark lg">WM</div><div><div className="brand-name">WaferMind</div><div className="brand-sub">AI Manufacturing Intelligence</div></div></div>
        <h1>Sign in to the fab console</h1>
        <p className="muted">Trace wafers, review AI inspections, and monitor yield with human-in-the-loop controls.</p>
        <form onSubmit={submit} className="form">
          <label>Username <input value={username} onChange={e=>setUsername(e.target.value)} autoComplete="username" required /></label>
          <label>Password <input type="password" value={password} onChange={e=>setPassword(e.target.value)} autoComplete="current-password" required /></label>
          {err && <div className="error-banner">{err}</div>}
          <button className="btn btn-primary" disabled={busy} type="submit">{busy ? "Signing in…" : "Sign in"}</button>
        </form>
        <div className="login-hint">Local demo: <code>admin</code> / <code>ChangeMe!123</code> (or your configured admin password).</div>
      </div>
      <div className="login-aside">
        <div className="aside-kicker">Built for the fab floor</div>
        <h2>From wafer lot to yield decision.</h2>
        <ul className="aside-list">
          <li><span className="li-dot" />Defect inspection with reviewable AI</li>
          <li><span className="li-dot" />End-to-end wafer traceability</li>
          <li><span className="li-dot" />Yield forecasts with confidence bounds</li>
          <li><span className="li-dot" />Equipment risk & process recommendations</li>
        </ul>
        <div className="aside-foot">Advisory outputs only. No auto-apply. Every decision auditable.</div>
      </div>
    </div>
  );
}
