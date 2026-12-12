import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { RecommendationView, ProcessRunView } from "../types";
import { Card, Badge, Err, fmtDate } from "../components/ui";
import { useAuth } from "../auth";

export function RecommendationsPage() {
  const { user } = useAuth();
  const [items, setItems] = useState<RecommendationView[]>([]);
  const [runs, setRuns] = useState<ProcessRunView[]>([]);
  const [runId, setRunId] = useState("");
  const [err, setErr] = useState<any>(null);
  const [busy, setBusy] = useState(false);
  const canManage = user && ["ADMIN","PROCESS_ENGINEER"].includes(user.role);
  const load = () => { api.get<RecommendationView[]>("/api/recommendations").then(setItems).catch(setErr); api.get<ProcessRunView[]>("/api/process-runs").then(setRuns).catch(()=>{}); };
  useEffect(() => { load(); }, []);
  const generate = async () => { if(!runId) return; setBusy(true); setErr(null); try { await api.post("/api/recommendations/generate", { processRunId: runId }); setRunId(""); load(); } catch(e:any){ setErr(e); } finally { setBusy(false); } };
  const act = async (id: string, action: "submit"|"approve"|"reject") => {
    setErr(null);
    try {
      if (action === "submit") await api.post(`/api/recommendations/${id}/submit`);
      else await api.post(`/api/recommendations/${id}/decision`, { approve: action==="approve", notes: action==="approve" ? "Approved in UI" : "Rejected in UI" });
      load();
    } catch(e:any){ setErr(e); }
  };
  return (
    <div className="page">
      <div className="page-head">
        <div><div className="eyebrow">Process optimization</div><h1>Recommendations</h1><p className="muted">AI-suggested process adjustments. <strong>Advisory only</strong> — nothing is auto-applied. Human approval required.</p></div>
      </div>
      <Err error={err} />
      {canManage && <Card title="Generate recommendation" className="mb">
        <div className="inline-form">
          <select value={runId} onChange={e=>setRunId(e.target.value)}>
            <option value="">Select a process run…</option>
            {runs.map(r => <option key={r.id} value={r.id}>{r.runCode} · {r.processName} · {r.lotCode} ({r.status})</option>)}
          </select>
          <button className="btn btn-primary" disabled={!runId || busy} onClick={generate}>{busy?"Generating…":"Generate"}</button>
        </div>
        <div className="muted small mt">Generates a bounded, explainable suggestion based on the selected run and its parameters.</div>
      </Card>}

      <Card title={`Recommendations (${items.length})`}>
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Run / Lot</th><th>Recommendation</th><th>Status</th><th>Model</th><th>Created</th><th></th></tr></thead>
          <tbody>
            {items.map(r => (
              <tr key={r.id}>
                <td><div className="cell-main">{r.runCode}</div><div className="cell-sub"><Link className="link" to={`/lots/${r.lotId}`}>{r.lotCode}</Link></div></td>
                <td><div className="cell-main">{r.title}</div><div className="cell-sub">{r.rationale || "—"}</div></td>
                <td><Badge status={r.status} /></td>
                <td className="mono">{r.modelVersion || "—"}</td>
                <td className="cell-sub">{fmtDate(r.createdAt)}</td>
                <td className="actions">
                  {canManage && r.status === "DRAFT" && <button className="btn btn-ghost sm" onClick={()=>act(r.id,"submit")}>Submit</button>}
                  {canManage && r.status === "PENDING_APPROVAL" && <>
                    <button className="btn btn-ghost sm" onClick={()=>act(r.id,"approve")}>Approve</button>
                    <button className="btn btn-ghost sm danger" onClick={()=>act(r.id,"reject")}>Reject</button>
                  </>}
                </td>
              </tr>
            ))}
            {items.length===0 && <tr><td colSpan={6} className="empty">No recommendations.</td></tr>}
          </tbody>
        </table></div>
      </Card>
    </div>
  );
}
