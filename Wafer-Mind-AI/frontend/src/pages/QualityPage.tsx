import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { IncidentView, LotView, WaferView, PageResponse } from "../types";
import { Card, Badge, Err, fmtDate } from "../components/ui";
import { useAuth } from "../auth";

export function QualityPage() {
  const { user } = useAuth();
  const [items, setItems] = useState<IncidentView[]>([]);
  const [lots, setLots] = useState<LotView[]>([]);
  const [wafers, setWafers] = useState<WaferView[]>([]);
  const [err, setErr] = useState<any>(null);
  const [form, setForm] = useState({ title:"", description:"", severity:"MEDIUM", lotId:"", waferId:"", containment:"" });
  const [busy, setBusy] = useState(false);
  const canCreate = user && ["ADMIN","QUALITY_ENGINEER","OPERATOR"].includes(user.role);
  const load = () => api.get<IncidentView[]>("/api/incidents").then(setItems).catch(setErr);
  useEffect(() => { load(); api.get<LotView[]>("/api/lots").then(setLots).catch(()=>{}); }, []);
  useEffect(() => { if(!form.lotId){ setWafers([]); return;} api.get<PageResponse<WaferView>>(`/api/wafers?lotId=${form.lotId}&size=200`).then(r=>setWafers(r.content||[])).catch(()=>setWafers([])); }, [form.lotId]);
  const submit = async (e: React.FormEvent) => {
    e.preventDefault(); setBusy(true); setErr(null);
    try {
      await api.post("/api/incidents", { title: form.title, description: form.description, severity: form.severity, lotId: form.lotId || null, waferId: form.waferId || null, containment: form.containment || null });
      setForm({ title:"", description:"", severity:"MEDIUM", lotId:"", waferId:"", containment:"" }); load();
    } catch(e:any){ setErr(e); } finally { setBusy(false); }
  };
  return (
    <div className="page">
      <div className="page-head">
        <div><div className="eyebrow">Quality management</div><h1>Incidents</h1><p className="muted">Track non-conformances, containment, and resolution.</p></div>
      </div>
      <Err error={err} />
      {canCreate && <Card title="Log incident" className="mb">
        <form className="form-grid" onSubmit={submit}>
          <label className="span-2">Title<input required value={form.title} onChange={e=>setForm({...form,title:e.target.value})} placeholder="e.g. Scratch cluster on LOT-..." /></label>
          <label>Severity
            <select value={form.severity} onChange={e=>setForm({...form,severity:e.target.value})}>
              {["LOW","MEDIUM","HIGH","CRITICAL"].map(s=><option key={s} value={s}>{s}</option>)}
            </select>
          </label>
          <label>Lot (optional)
            <select value={form.lotId} onChange={e=>setForm({...form,lotId:e.target.value, waferId:""})}>
              <option value="">None</option>
              {lots.map(l=><option key={l.id} value={l.id}>{l.lotCode}</option>)}
            </select>
          </label>
          <label>Wafer (optional)
            <select value={form.waferId} onChange={e=>setForm({...form,waferId:e.target.value})} disabled={!form.lotId}>
              <option value="">{form.lotId?"None":"Select lot first"}</option>
              {wafers.map(w=><option key={w.id} value={w.id}>{w.waferCode}</option>)}
            </select>
          </label>
          <label className="span-2">Description<textarea required rows={3} value={form.description} onChange={e=>setForm({...form,description:e.target.value})} /></label>
          <label className="span-2">Containment (optional)<input value={form.containment} onChange={e=>setForm({...form,containment:e.target.value})} /></label>
          <div className="form-actions span-2"><button className="btn btn-primary" disabled={busy}>{busy?"Saving…":"Create incident"}</button></div>
        </form>
      </Card>}

      <Card title={`Incidents (${items.length})`}>
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Incident</th><th>Severity</th><th>Status</th><th>Scope</th><th>Opened</th></tr></thead>
          <tbody>
            {items.map(i => (
              <tr key={i.id}>
                <td><div className="cell-main">{i.incidentCode} · {i.title}</div><div className="cell-sub">{i.description.slice(0,120)}{i.description.length>120?"…":""}</div></td>
                <td><Badge status={i.severity} /></td>
                <td><Badge status={i.status} /></td>
                <td className="cell-sub">{i.lotCode ? <Link className="link" to={`/lots/${i.lotId}`}>{i.lotCode}</Link> : "—"} {i.waferCode ? <>· <Link className="link" to={`/wafers/${i.waferId}`}>{i.waferCode}</Link></> : ""}</td>
                <td className="cell-sub">{fmtDate(i.openedAt)}</td>
              </tr>
            ))}
            {items.length===0 && <tr><td colSpan={5} className="empty">No incidents.</td></tr>}
          </tbody>
        </table></div>
      </Card>
    </div>
  );
}
