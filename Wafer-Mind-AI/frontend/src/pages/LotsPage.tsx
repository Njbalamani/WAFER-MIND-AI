import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { LotView } from "../types";
import { Card, Badge, Err, fmtPct, fmtDate } from "../components/ui";
import { useAuth } from "../auth";

export function LotsPage() {
  const { user } = useAuth();
  const [lots, setLots] = useState<LotView[]>([]);
  const [err, setErr] = useState<any>(null);
  const [q, setQ] = useState("");
  const [show, setShow] = useState(false);
  const [form, setForm] = useState({ lotCode: "", productCode: "", productName: "", quantity: 25, notes: "" });
  const [busy, setBusy] = useState(false);
  const load = () => api.get<LotView[]>("/api/lots").then(setLots).catch(setErr);
  useEffect(() => { load(); }, []);
  const canEdit = user && ["ADMIN","OPERATOR","PROCESS_ENGINEER"].includes(user.role);
  const filtered = lots.filter(l => [l.lotCode,l.productCode,l.productName,l.status].join(" ").toLowerCase().includes(q.toLowerCase()));
  const submit = async (e: React.FormEvent) => {
    e.preventDefault(); setBusy(true); setErr(null);
    try { await api.post("/api/lots", form); setShow(false); setForm({lotCode:"",productCode:"",productName:"",quantity:25,notes:""}); load(); }
    catch(e:any){ setErr(e); } finally { setBusy(false); }
  };
  return (
    <div className="page">
      <div className="page-head">
        <div><div className="eyebrow">Traceability</div><h1>Lots</h1><p className="muted">Production lots and their wafer/yield status.</p></div>
        <div className="head-actions">
          <input className="search" placeholder="Search lots…" value={q} onChange={e=>setQ(e.target.value)} />
          {canEdit && <button className="btn btn-primary" onClick={()=>setShow(s=>!s)}>{show?"Cancel":"New lot"}</button>}
        </div>
      </div>
      <Err error={err} />
      {show && <Card title="Create lot" className="mb">
        <form className="form-grid" onSubmit={submit}>
          <label>Lot code<input required value={form.lotCode} onChange={e=>setForm({...form,lotCode:e.target.value})} placeholder="LOT-2026-001"/></label>
          <label>Product code<input required value={form.productCode} onChange={e=>setForm({...form,productCode:e.target.value})} placeholder="WM-LOGIC-01"/></label>
          <label>Product name<input required value={form.productName} onChange={e=>setForm({...form,productName:e.target.value})} placeholder="Logic Die A"/></label>
          <label>Quantity<input type="number" min={1} max={500} value={form.quantity} onChange={e=>setForm({...form,quantity:Number(e.target.value)})}/></label>
          <label className="span-2">Notes<input value={form.notes} onChange={e=>setForm({...form,notes:e.target.value})} placeholder="Optional"/></label>
          <div className="form-actions span-2"><button className="btn btn-primary" disabled={busy}>{busy?"Creating…":"Create lot"}</button></div>
        </form>
      </Card>}
      <Card>
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Lot</th><th>Product</th><th>Status</th><th>Stage</th><th>Wafers</th><th>Latest yield</th><th>Open incidents</th><th>Updated</th></tr></thead>
          <tbody>
            {filtered.map(l => (
              <tr key={l.id}>
                <td><Link className="link" to={`/lots/${l.id}`}>{l.lotCode}</Link>{l.synthetic && <span className="chip-syn">demo</span>}</td>
                <td><div className="cell-main">{l.productName}</div><div className="cell-sub">{l.productCode}</div></td>
                <td><Badge status={l.status} /></td>
                <td className="mono">{l.currentStage.replace(/_/g," ")}</td>
                <td>{l.waferCount}</td>
                <td>{l.latestYield != null ? <span>{fmtPct(l.latestYield)} <span className="cell-sub">conf {fmtPct((l.latestYieldConfidence||0)*100,0)}</span></span> : "—"}</td>
                <td>{l.openIncidents > 0 ? <span className="pill-bad">{l.openIncidents}</span> : <span className="muted">0</span>}</td>
                <td className="cell-sub">{fmtDate(l.updatedAt)}</td>
              </tr>
            ))}
            {filtered.length===0 && <tr><td colSpan={8} className="empty">No lots found.</td></tr>}
          </tbody>
        </table></div>
      </Card>
    </div>
  );
}
