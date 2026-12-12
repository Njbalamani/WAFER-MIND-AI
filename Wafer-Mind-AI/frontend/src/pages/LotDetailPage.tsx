import React, { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api } from "../api/client";
import type { LotView, WaferView, PageResponse } from "../types";
import { Card, Badge, Err, fmtPct, fmtDate } from "../components/ui";

export function LotDetailPage() {
  const { id } = useParams();
  const [lot, setLot] = useState<LotView | null>(null);
  const [wafers, setWafers] = useState<WaferView[]>([]);
  const [report, setReport] = useState<any>(null);
  const [err, setErr] = useState<any>(null);
  useEffect(() => {
    if (!id) return;
    Promise.all([
      api.get<LotView>(`/api/lots/${id}`),
      api.get<PageResponse<WaferView>>(`/api/wafers?lotId=${id}&size=100`),
      api.get<any>(`/api/lots/${id}/quality-report`).catch(() => null),
    ]).then(([l, w, r]) => { setLot(l); setWafers(w.content || []); setReport(r); }).catch(setErr);
  }, [id]);
  if (err) return <div className="page"><Err error={err} /></div>;
  if (!lot) return <div className="page-loading"><div className="spinner" /> Loading lot…</div>;
  return (
    <div className="page">
      <div className="page-head">
        <div><div className="eyebrow"><Link className="link" to="/lots">Lots</Link> / {lot.lotCode}</div>
          <h1>{lot.lotCode}</h1>
          <p className="muted">{lot.productName} ({lot.productCode}) · {lot.quantity} planned · {lot.waferCount} wafers tracked</p></div>
        <div className="head-actions"><Badge status={lot.status} /> <Badge status={lot.currentStage} /></div>
      </div>
      <div className="stats-grid">
        <div className="stat"><div className="stat-label">Latest predicted yield</div><div className="stat-value">{fmtPct(lot.latestYield ?? null)}</div><div className="stat-sub">{lot.latestYieldConfidence != null ? `Confidence ${fmtPct(lot.latestYieldConfidence*100,0)}` : "No prediction yet"}</div></div>
        <div className="stat"><div className="stat-label">Open incidents</div><div className="stat-value">{lot.openIncidents}</div></div>
        <div className="stat"><div className="stat-label">Created</div><div className="stat-value sm">{fmtDate(lot.createdAt)}</div></div>
        <div className="stat"><div className="stat-label">Updated</div><div className="stat-value sm">{fmtDate(lot.updatedAt)}</div></div>
      </div>
      {lot.notes && <Card title="Notes" className="mb"><div className="muted">{lot.notes}</div></Card>}
      <Card title={`Wafers (${wafers.length})`}>
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Wafer</th><th>Slot</th><th>Status</th><th>Stage</th><th>Defects</th><th>Last inspection</th></tr></thead>
          <tbody>
            {wafers.map(w => (
              <tr key={w.id}>
                <td><Link className="link" to={`/wafers/${w.id}`}>{w.waferCode}</Link></td>
                <td className="mono">#{w.slotNumber}</td>
                <td><Badge status={w.status} /></td>
                <td className="mono">{w.currentStage.replace(/_/g," ")}</td>
                <td>{w.defectCount > 0 ? <span>{w.defectCount} <span className="cell-sub">({w.openDefects} open)</span></span> : <span className="muted">0</span>}</td>
                <td className="cell-sub">{fmtDate(w.lastInspectionAt)}</td>
              </tr>
            ))}
            {wafers.length===0 && <tr><td colSpan={6} className="empty">No wafers in this lot.</td></tr>}
          </tbody>
        </table></div>
      </Card>
      {report && <Card title="Quality report">
        <pre className="code-block">{JSON.stringify(report, null, 2)}</pre>
      </Card>}
    </div>
  );
}
