import React from "react";
import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../auth";

const nav = [
  { to: "/", label: "Dashboard", end: true },
  { to: "/lots", label: "Lots & Wafers" },
  { to: "/inspections", label: "Inspections" },
  { to: "/yield", label: "Yield" },
  { to: "/equipment", label: "Equipment" },
  { to: "/quality", label: "Quality" },
  { to: "/recommendations", label: "Recommendations" },
  { to: "/admin", label: "Admin", roles: ["ADMIN"] as string[] },
];

export function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const onLogout = async () => { await logout(); navigate("/login"); };
  return (
    <div className="app">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark">WM</div>
          <div>
            <div className="brand-name">WaferMind</div>
            <div className="brand-sub">AI Manufacturing Intelligence</div>
          </div>
        </div>
        <nav className="nav">
          {nav.filter(n => !n.roles || (user && n.roles.includes(user.role))).map(n => (
            <NavLink key={n.to} to={n.to} end={n.end} className={({isActive}) => "nav-link" + (isActive ? " active" : "")}>
              <span className="nav-dot" />{n.label}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">
          <div className="env-pill"><span className="dot-live" /> Local environment</div>
          <div className="sidebar-note">Advisory AI — human review required.</div>
        </div>
      </aside>
      <div className="main">
        <header className="topbar">
          <div className="topbar-left">
            <div className="page-kicker">Semiconductor fab operations</div>
          </div>
          <div className="topbar-right">
            <div className="user-chip">
              <div className="avatar">{(user?.displayName || user?.username || "?").slice(0,1).toUpperCase()}</div>
              <div className="user-meta">
                <div className="user-name">{user?.displayName || user?.username}</div>
                <div className="user-role">{user?.role?.replace(/_/g, " ")}</div>
              </div>
            </div>
            <button className="btn btn-ghost" onClick={onLogout}>Sign out</button>
          </div>
        </header>
        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
