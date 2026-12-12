import React, { useEffect, useState } from "react";
import { api } from "../api/client";
import type { EquipmentView, EquipmentDetail } from "../types";
import { Card, Badge, Err, fmtPct, fmtDate } from "../components/ui";

export function EquipmentPage() {
  const [items, setItems] = useState<EquipmentView[]>([]);
  const [sel, setSel] = useState<EquipmentDetail | null>(null);
  const [err, setErr] = useState<any>(null);
  const [busy, setBusy] = useState(false);
  const load = () => api.get<EquipmentView[]>("/api/equipment").then(setItems).catch(setErr);
  useEffect(() => { load(); }, []);
  const open = async (id: string) => { try { setSel(await api.get<EquipmentDetail>(`/api/equipment/${id}`)); } catch(e:any){ setErr(e); } };
  const assess = async (id: string) => { setBusy(true); setErr(null); try { await api.post(`/api/equipment/${id}/assess-risk`); await load(); await open(id); } catch(e:any){ setErr(e); } finally { setBusy(false); } };
  return (
    <div className="page">
      <div className="page-head">
        <div><div className="eyebrow">Asset health</div><h1>Equipment</h1><p className="muted">Monitor equipment status, telemetry, and advisory risk scores.</p></div>
      </div>
      <Err error={err} />
      <div className="grid-2">
        <Card title={`Equipment (${items.length})`}>
          <div className="table-wrap"><table className="table clickable">
            <thead><tr><th>Code</th><th>Status</th><th>Health</th><th>Risk</th><th>Util.</th></tr></thead>
            <tbody>
              {items.map(e => (
                <tr key={e.id} onClick={()=>open(e.id)} className={sel?.equipment.id===e.id?"row-selected":""}>
                  <td><div className="cell-main">{e.equipmentCode}</div><div className="cell-sub">{e.name}</div></td>
                  <td><Badge status={e.status} /></td>
                  <td>{fmtPct(e.healthScore,0)}</td>
                  <td><span className={e.riskScore>=60?"pill-bad":e.riskScore>=30?"pill-warn":"muted"}>{fmtPct(e.riskScore,0)}</span></td>
                  <td>{fmtPct(e.utilizationPercent,0)}</td>
                </tr>
              ))}
              {items.length===0 && <tr><td colSpan={5} className="empty">No equipment.</td></tr>}
            </tbody>
          </table></div>
        </Card>
        <Card title={sel ? `${sel.equipment.equipmentCode} detail` : "Select equipment"} right={sel && <button className="btn btn-ghost" disabled={busy} onClick={()=>assess(sel.equipment.id)}>{busy?"Assessing…":"Assess risk"}</button>}>
          {!sel ? <div className="empty">Pick an equipment row to see telemetry and maintenance.</div> : (
            <div>
              <div className="kv mb">
                <div><span className="k">Name</span><span className="v">{sel.equipment.name}</span></div>
                <div><span className="k">Type</span><span className="v">{sel.equipment.equipmentType}</span></div>
                <div><span className="k">Location</span><span className="v">{sel.equipment.location}</span></div>
                <div><span className="k">Status</span><span className="v"><Badge status={sel.equipment.status} /></span></div>
                <div><span className="k">Health</span><span className="v">{fmtPct(sel.equipment.healthScore,0)}</span></div>
                <div><span className="k">Risk</span><span className="v">{fmtPct(sel.equipment.riskScore,0)}</span></div>
              </div>
              <h4 className="subhead">Recent telemetry</h4>
              <div className="table-wrap"><table className="table compact">
                <thead><tr><th>Sensor</th><th>Value</th><th>Status</th><th>When</th></tr></thead>
                <tbody>
                  {sel.telemetry.slice(0,12).map(t => (<tr key={t.id}><td>{t.sensorName}</td><td className="mono">{t.value} {t.unit}</td><td><Badge status={t.status} /></td><td className="cell-sub">{fmtDate(t.recordedAt)}</td></tr>))}
                  {sel.telemetry.length===0 && <tr><td colSpan={4} className="empty">No telemetry.</td></tr>}
                </tbody>
              </table></div>
              <h4 className="subhead">Maintenance</h4>
              <div className="list">
                {sel.maintenance.slice(0,6).map(m => (<div className="list-row" key={m.id}><div><div className="cell-main">{m.recordType} — {m.description}</div><div className="cell-sub">{fmtDate(m.scheduledFor || m.createdAt)}</div></div><Badge status={m.status} /></div>))}
                {sel.maintenance.length===0 && <div className="empty">No maintenance records.</div>}
              </div>
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
