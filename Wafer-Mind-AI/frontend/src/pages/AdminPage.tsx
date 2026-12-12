import React, { useEffect, useState } from "react";
import { api } from "../api/client";
import type { UserView, AuditView, PageResponse } from "../types";
import { Card, Badge, Err, fmtDate } from "../components/ui";
import { useAuth } from "../auth";

export function AdminPage() {
  const { user } = useAuth();
  const [users, setUsers] = useState<UserView[]>([]);
  const [audit, setAudit] = useState<AuditView[]>([]);
  const [err, setErr] = useState<any>(null);
  const isAdmin = user?.role === "ADMIN";
  useEffect(() => {
    if (isAdmin) api.get<UserView[]>("/api/admin/users").then(setUsers).catch(setErr);
    api.get<PageResponse<AuditView>>("/api/audit?size=50").then(r=>setAudit(r.content||[])).catch(()=>{});
  }, [isAdmin]);
  return (
    <div className="page">
      <div className="page-head">
        <div><div className="eyebrow">Administration</div><h1>Users & audit</h1><p className="muted">Manage access and review the system audit trail.</p></div>
      </div>
      <Err error={err} />
      {isAdmin && <Card title={`Users (${users.length})`} className="mb">
        <div className="table-wrap"><table className="table">
          <thead><tr><th>User</th><th>Role</th><th>Status</th><th>Last login</th><th>Created</th></tr></thead>
          <tbody>
            {users.map(u => (<tr key={u.id}><td><div className="cell-main">{u.displayName}</div><div className="cell-sub">@{u.username}{u.email?` · ${u.email}`:""}</div></td><td className="mono">{u.role.replace(/_/g," ")}</td><td>{u.enabled ? <span className="badge badge-good">ENABLED</span> : <span className="badge badge-bad">DISABLED</span>}</td><td className="cell-sub">{fmtDate(u.lastLoginAt)}</td><td className="cell-sub">{fmtDate(u.createdAt)}</td></tr>))}
            {users.length===0 && <tr><td colSpan={5} className="empty">No users.</td></tr>}
          </tbody>
        </table></div>
      </Card>}
      <Card title={`Audit log (${audit.length})`}>
        <div className="table-wrap"><table className="table">
          <thead><tr><th>When</th><th>Actor</th><th>Action</th><th>Entity</th><th>IP</th></tr></thead>
          <tbody>
            {audit.map(a => (<tr key={a.id}><td className="cell-sub">{fmtDate(a.createdAt)}</td><td>{a.actorUsername || "—"}</td><td className="mono">{a.action}</td><td className="cell-sub">{a.entityType}{a.entityId?` · ${a.entityId.slice(0,8)}`:""}</td><td className="cell-sub mono">{a.ipAddress || "—"}</td></tr>))}
            {audit.length===0 && <tr><td colSpan={5} className="empty">No audit entries (or insufficient permission).</td></tr>}
          </tbody>
        </table></div>
      </Card>
    </div>
  );
}
