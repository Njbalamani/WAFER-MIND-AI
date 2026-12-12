import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { InspectionView, PageResponse, LotView, WaferView } from "../types";
import { Card, Badge, Err, fmtDate, fmtPct } from "../components/ui";
import { useAuth } from "../auth";

export function InspectionsPage() {
  const { user } = useAuth();
  const [items, setItems] = useState<InspectionView[]>([]);
  const [lots, setLots] = useState<LotView[]>([]);
  const [wafers, setWafers] = useState<WaferView[]>([]);
  const [lotId, setLotId] = useState("");
  const [waferId, setWaferId] = useState("");
  const [file, setFile] = useState<File | null>(null);
  const [err, setErr] = useState<any>(null);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<string | null>(null);
  const canCreate = user && ["ADMIN","OPERATOR","QUALITY_ENGINEER","PROCESS_ENGINEER"].includes(user.role);

  const load = () => api.get<PageResponse<InspectionView>>("/api/inspections?size=50").then(r=>setItems(r.content||[])).catch(setErr);
  useEffect(() => { load(); api.get<LotView[]>("/api/lots").then(setLots).catch(()=>{}); }, []);
  useEffect(() => { if (!lotId) { setWafers([]); setWaferId(""); return; } api.get<PageResponse<WaferView>>(`/api/wafers?lotId=${lotId}&size=200`).then(r=>setWafers(r.content||[])).catch(()=>setWafers([])); }, [lotId]);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault(); if (!waferId || !file) return;
    setBusy(true); setErr(null); setMsg(null);
    try {
      const fd = new FormData(); fd.append("file", file);
      const res = await api.upload<any>(`/api/inspections?waferId=${encodeURIComponent(waferId)}`, fd);
      setMsg(`Inspection ${res?.inspection?.inspectionCode || "created"} — ${res?.inspection?.status || "submitted"}.`);
      setFile(null); (document.getElementById("insp-file") as HTMLInputElement|null)?.value && ((document.getElementById("insp-file") as HTMLInputElement).value = "");
      load();
    } catch(e:any){ setErr(e); } finally { setBusy(false); }
  };

  return (
    <div className="page">
      <div className="page-head">
        <div><div className="eyebrow">Defect intelligence</div><h1>Inspections</h1><p className="muted">Upload wafer images for advisory AI classification. All results require human review.</p></div>
      </div>
      <Err error={err} />
      {msg && <div className="ok-banner">{msg}</div>}
      {canCreate && <Card title="New inspection" className="mb">
        <form className="form-grid" onSubmit={submit}>
          <label>Lot
            <select value={lotId} onChange={e=>{setLotId(e.target.value); setWaferId("");}}>
              <option value="">Select lot…</option>
              {lots.map(l => <option key={l.id} value={l.id}>{l.lotCode} — {l.productName}</option>)}
            </select>
          </label>
          <label>Wafer
            <select value={waferId} onChange={e=>setWaferId(e.target.value)} disabled={!lotId}>
              <option value="">{lotId ? "Select wafer…" : "Select a lot first"}</option>
              {wafers.map(w => <option key={w.id} value={w.id}>{w.waferCode} (slot #{w.slotNumber})</option>)}
            </select>
          </label>
          <label className="span-2">Wafer image
            <input id="insp-file" type="file" accept="image/*" onChange={e=>setFile(e.target.files?.[0] || null)} />
          </label>
          <div className="form-actions span-2">
            <button className="btn btn-primary" disabled={busy || !waferId || !file}>{busy?"Uploading & analyzing…":"Upload & analyze"}</button>
            <span className="muted small">Image is stored locally and sent to the AI service for advisory classification.</span>
          </div>
        </form>
      </Card>}

      <Card title={`Recent inspections (${items.length})`}>
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Inspection</th><th>Wafer / Lot</th><th>Status</th><th>Prediction</th><th>Confidence</th><th>Defects</th><th>Review</th><th>Created</th></tr></thead>
          <tbody>
            {items.map(i => (
              <tr key={i.id}>
                <td className="mono">{i.inspectionCode}{i.synthetic && <span className="chip-syn">demo</span>}</td>
                <td><div className="cell-main"><Link className="link" to={`/wafers/${i.waferId}`}>{i.waferCode}</Link></div><div className="cell-sub"><Link className="link muted" to={`/lots/${i.lotId}`}>{i.lotCode}</Link></div></td>
                <td><Badge status={i.status} /></td>
                <td>{i.predictedClass || "—"}</td>
                <td>{i.aiConfidence != null ? fmtPct(i.aiConfidence*100,0) : "—"}</td>
                <td>{i.defectCount}</td>
                <td>{i.requiresReview ? <span className="pill-warn">Needs review</span> : <span className="muted">—</span>}</td>
                <td className="cell-sub">{fmtDate(i.createdAt)}</td>
              </tr>
            ))}
            {items.length===0 && <tr><td colSpan={8} className="empty">No inspections yet.</td></tr>}
          </tbody>
        </table></div>
      </Card>
    </div>
  );
}
