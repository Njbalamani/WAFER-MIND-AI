import React, { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api } from "../api/client";
import type { WaferDetail, TraceabilityView } from "../types";
import { Card, Badge, Err, fmtDate, fmtPct } from "../components/ui";

export function WaferDetailPage() {
  const { id } = useParams();
  const [detail, setDetail] = useState<WaferDetail | null>(null);
  const [trace, setTrace] = useState<TraceabilityView | null>(null);
  const [tab, setTab] = useState<"overview"|"trace">("overview");
  const [err, setErr] = useState<any>(null);
  useEffect(() => {
    if (!id) return;
    api.get<WaferDetail>(`/api/wafers/${id}`).then(setDetail).catch(setErr);
    api.get<TraceabilityView>(`/api/wafers/${id}/traceability`).then(setTrace).catch(()=>{});
  }, [id]);
  if (err) return <div className="page"><Err error={err} /></div>;
  if (!detail) return <div className="page-loading"><div className="spinner" /> Loading wafer…</div>;
  const w = detail.wafer;
  return (
    <div className="page">
      <div className="page-head">
        <div><div className="eyebrow"><Link className="link" to="/lots">Lots</Link> / <Link className="link" to={`/lots/${w.lotId}`}>{w.lotCode}</Link> / {w.waferCode}</div>
          <h1>{w.waferCode}</h1>
          <p className="muted">Slot #{w.slotNumber} · {w.diameterMm}mm · {w.dieGridSize} die grid</p></div>
        <div className="head-actions"><Badge status={w.status} /><Badge status={w.currentStage} /></div>
      </div>
      <div className="tabs">
        <button className={"tab "+(tab==="overview"?"active":"")} onClick={()=>setTab("overview")}>Overview</button>
        <button className={"tab "+(tab==="trace"?"active":"")} onClick={()=>setTab("trace")}>Traceability</button>
      </div>

      {tab==="overview" && <>
        <div className="stats-grid">
          <div className="stat"><div className="stat-label">Defects</div><div className="stat-value">{w.defectCount}</div><div className="stat-sub">{w.openDefects} open</div></div>
          <div className="stat"><div className="stat-label">Inspections</div><div className="stat-value">{detail.inspections.length}</div></div>
          <div className="stat"><div className="stat-label">Last inspection</div><div className="stat-value sm">{fmtDate(w.lastInspectionAt)}</div></div>
          <div className="stat"><div className="stat-label">Yield predictions</div><div className="stat-value">{detail.yieldPredictions.length}</div></div>
        </div>

        <Card title="Inspections">
          <div className="table-wrap"><table className="table">
            <thead><tr><th>Inspection</th><th>Status</th><th>Predicted</th><th>Confidence</th><th>Defects</th><th>When</th></tr></thead>
            <tbody>
              {detail.inspections.map(i => (
                <tr key={i.id}><td className="mono">{i.inspectionCode}</td><td><Badge status={i.status} /></td>
                  <td>{i.predictedClass || "—"}</td><td>{i.aiConfidence != null ? fmtPct(i.aiConfidence*100,0) : "—"}</td>
                  <td>{i.defectCount}</td><td className="cell-sub">{fmtDate(i.createdAt)}</td></tr>
              ))}
              {detail.inspections.length===0 && <tr><td colSpan={6} className="empty">No inspections.</td></tr>}
            </tbody>
          </table></div>
        </Card>

        <div className="grid-2">
          <Card title="Defects">
            <div className="table-wrap"><table className="table">
              <thead><tr><th>Type</th><th>Severity</th><th>Confidence</th><th>Source</th><th>Status</th></tr></thead>
              <tbody>
                {detail.defects.map(d => (<tr key={d.id}><td>{d.defectType}</td><td><Badge status={d.severity} /></td><td>{fmtPct(d.confidence*100,0)}</td><td className="mono">{d.source}</td><td><Badge status={d.status} /></td></tr>))}
                {detail.defects.length===0 && <tr><td colSpan={5} className="empty">No defects recorded.</td></tr>}
              </tbody>
            </table></div>
          </Card>
          <Card title="Yield predictions">
            <div className="list">
              {detail.yieldPredictions.map(y => (
                <div className="list-row" key={y.id}>
                  <div><div className="cell-main">{fmtPct(y.predictedYield)} <span className="cell-sub">( {fmtPct(y.lowerBound)} – {fmtPct(y.upperBound)} )</span></div>
                    <div className="cell-sub">{y.modelVersion} · conf {fmtPct(y.confidence*100,0)} {y.advisoryOnly && <span className="chip-syn">advisory</span>}</div></div>
                  <div className="cell-sub">{fmtDate(y.createdAt)}</div>
                </div>
              ))}
              {detail.yieldPredictions.length===0 && <div className="empty">No yield predictions.</div>}
            </div>
          </Card>
        </div>
      </>}

      {tab==="trace" && (
        !trace ? <div className="empty">No traceability data.</div> :
        <div className="trace">
          <Card title="Lot context">
            <div className="kv"><div><span className="k">Lot</span><span className="v"><Link className="link" to={`/lots/${trace.lot.id}`}>{trace.lot.lotCode}</Link></span></div>
              <div><span className="k">Product</span><span className="v">{trace.lot.productName}</span></div>
              <div><span className="k">Lot status</span><span className="v"><Badge status={trace.lot.status} /></span></div></div>
          </Card>
          <Card title={`Process runs (${trace.processRuns.length})`}>
            <div className="table-wrap"><table className="table">
              <thead><tr><th>Run</th><th>Process</th><th>Stage</th><th>Status</th><th>Equipment</th><th>Out of spec</th><th>Started</th></tr></thead>
              <tbody>
                {trace.processRuns.map(r => (<tr key={r.id}><td className="mono">{r.runCode}</td><td>{r.processName}</td><td className="mono">{r.stage.replace(/_/g," ")}</td><td><Badge status={r.status} /></td><td>{r.equipmentCode || "—"}</td><td>{r.outOfSpecCount>0?<span className="pill-bad">{r.outOfSpecCount}</span>:"0"}</td><td className="cell-sub">{fmtDate(r.startedAt)}</td></tr>))}
                {trace.processRuns.length===0 && <tr><td colSpan={7} className="empty">No process runs.</td></tr>}
              </tbody>
            </table></div>
          </Card>
          <Card title={`Inspections (${trace.inspections.length})`}>
            <div className="list">{trace.inspections.map(d => (<div className="list-row" key={d.inspection.id}><div><div className="cell-main">{d.inspection.inspectionCode} · {d.inspection.predictedClass || "Unclassified"}</div><div className="cell-sub">{d.defects.length} defect(s) · {d.inspection.modelVersion || "—"}</div></div><div className="row-right"><Badge status={d.inspection.status} /></div></div>))}{trace.inspections.length===0 && <div className="empty">No inspections.</div>}</div>
          </Card>
          <Card title={`Incidents (${trace.incidents.length})`}>
            <div className="list">{trace.incidents.map(i => (<div className="list-row" key={i.id}><div><div className="cell-main">{i.incidentCode} · {i.title}</div><div className="cell-sub">{i.description}</div></div><div className="row-right"><Badge status={i.severity} /><Badge status={i.status} /></div></div>))}{trace.incidents.length===0 && <div className="empty">No incidents.</div>}</div>
          </Card>
          <Card title={`Audit trail (${trace.auditTrail.length})`}>
            <div className="table-wrap"><table className="table"><thead><tr><th>When</th><th>Actor</th><th>Action</th><th>Entity</th></tr></thead><tbody>
              {trace.auditTrail.map(a => (<tr key={a.id}><td className="cell-sub">{fmtDate(a.createdAt)}</td><td>{a.actorUsername || "—"}</td><td className="mono">{a.action}</td><td className="cell-sub">{a.entityType} {a.entityId ? `· ${a.entityId.slice(0,8)}`:""}</td></tr>))}
              {trace.auditTrail.length===0 && <tr><td colSpan={4} className="empty">No audit entries.</td></tr>}
            </tbody></table></div>
          </Card>
        </div>
      )}
    </div>
  );
}
