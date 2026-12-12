import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis, BarChart, Bar, Cell } from "recharts";
import { api } from "../api/client";
import type { DashboardSummary } from "../types";
import { Card, Stat, Badge, Err, fmtPct } from "../components/ui";

export function DashboardPage() {
  const [data, setData] = useState<DashboardSummary | null>(null);
  const [err, setErr] = useState<any>(null);
  const [loading, setLoading] = useState(true);
  useEffect(() => { api.get<DashboardSummary>("/api/dashboard/summary").then(setData).catch(setErr).finally(()=>setLoading(false)); }, []);
  if (loading) return <div className="page-loading"><div className="spinner" /> Loading dashboard…</div>;
  return (
    <div className="page">
      <div className="page-head">
        <div><div className="eyebrow">Overview</div><h1>Operations dashboard</h1><p className="muted">Live view of lots, yield, inspections, and equipment health. {data?.demoData && <span className="demo-tag">Demo data</span>}</p></div>
        <div className="head-meta">Updated {data ? new Date(data.generatedAt).toLocaleTimeString() : "—"}</div>
      </div>
      <Err error={err} />
      {data && (<>
        <div className="stats-grid">
          <Stat label="Lots in progress" value={data.lotsInProgress} />
          <Stat label="Wafers tracked" value={data.wafersTracked} />
          <Stat label="Avg predicted yield" value={fmtPct(data.averagePredictedYield)} tone={data.averagePredictedYield >= 90 ? "good" : data.averagePredictedYield >= 75 ? "warn" : "bad"} sub="advisory" />
          <Stat label="Open inspections" value={data.openInspections} tone={data.openInspections > 0 ? "warn" : "good"} />
          <Stat label="Equipment at risk" value={data.equipmentAtRisk} tone={data.equipmentAtRisk > 0 ? "bad" : "good"} />
          <Stat label="Open incidents" value={data.openIncidents} tone={data.openIncidents > 0 ? "warn" : "good"} />
        </div>

        <div className="grid-2">
          <Card title="Yield trend (latest per lot)" className="span-2">
            {data.yieldTrend.length === 0 ? <div className="empty">No yield predictions yet.</div> :
            <div style={{width:"100%", height:280}}>
              <ResponsiveContainer>
                <AreaChart data={data.yieldTrend} margin={{top:10,right:20,left:0,bottom:0}}>
                  <defs>
                    <linearGradient id="yG" x1="0" y1="0" x2="0" y2="1"><stop offset="5%" stopColor="#3dd6a3" stopOpacity={0.35}/><stop offset="95%" stopColor="#3dd6a3" stopOpacity={0}/></linearGradient>
                  </defs>
                  <CartesianGrid stroke="rgba(255,255,255,0.06)" vertical={false} />
                  <XAxis dataKey="label" tick={{fill:"#8a93a3", fontSize:12}} axisLine={false} tickLine={false} />
                  <YAxis domain={[0,100]} tick={{fill:"#8a93a3", fontSize:12}} axisLine={false} tickLine={false} unit="%" />
                  <Tooltip contentStyle={{background:"#141a22", border:"1px solid #2a3340", borderRadius:8, color:"#e8ecf1"}} formatter={(v:any)=>[Number(v).toFixed(1)+"%","Yield"]} />
                  <Area type="monotone" dataKey="predictedYield" stroke="#3dd6a3" fill="url(#yG)" strokeWidth={2} name="Predicted yield" />
                </AreaChart>
              </ResponsiveContainer>
            </div>}
          </Card>
          <Card title="Defects (last 7 days)">
            {Object.keys(data.defectDistribution).length === 0 ? <div className="empty">No recent defects.</div> :
            <div style={{width:"100%", height:260}}>
              <ResponsiveContainer>
                <BarChart data={Object.entries(data.defectDistribution).map(([name,value])=>({name: name.replace(/_/g," "), value}))} layout="vertical" margin={{left:10,right:20}}>
                  <CartesianGrid stroke="rgba(255,255,255,0.06)" horizontal={false} />
                  <XAxis type="number" tick={{fill:"#8a93a3", fontSize:12}} axisLine={false} tickLine={false} />
                  <YAxis type="category" dataKey="name" width={110} tick={{fill:"#c7ced8", fontSize:12}} axisLine={false} tickLine={false} />
                  <Tooltip contentStyle={{background:"#141a22", border:"1px solid #2a3340", borderRadius:8, color:"#e8ecf1"}} />
                  <Bar dataKey="value" radius={[0,4,4,0]} fill="#5aa2ff" />
                </BarChart>
              </ResponsiveContainer>
            </div>}
          </Card>
        </div>

        <div className="grid-2">
          <Card title="Equipment health">
            <div className="table-wrap"><table className="table">
              <thead><tr><th>Equipment</th><th>Status</th><th>Health</th><th>Risk</th><th>Util.</th></tr></thead>
              <tbody>
                {data.equipmentHealth.map(e => (
                  <tr key={e.id}><td><div className="cell-main">{e.equipmentCode}</div><div className="cell-sub">{e.name}</div></td>
                    <td><Badge status={e.status} /></td>
                    <td><Meter value={e.healthScore} /></td>
                    <td><Meter value={e.riskScore} invert /></td>
                    <td>{fmtPct(e.utilizationPercent,0)}</td></tr>
                ))}
                {data.equipmentHealth.length===0 && <tr><td colSpan={5} className="empty">No equipment.</td></tr>}
              </tbody>
            </table></div>
          </Card>
          <Card title="Recent incidents">
            <div className="list">
              {data.recentIncidents.map(i => (
                <div className="list-row" key={i.id}>
                  <div><div className="cell-main">{i.incidentCode} · {i.title}</div><div className="cell-sub">{i.lotCode || "—"} {i.waferCode ? `· ${i.waferCode}`:""}</div></div>
                  <div className="row-right"><Badge status={i.severity} /><Badge status={i.status} /></div>
                </div>
              ))}
              {data.recentIncidents.length===0 && <div className="empty">No incidents.</div>}
            </div>
          </Card>
        </div>

        <Card title="Recent recommendations">
          <div className="table-wrap"><table className="table">
            <thead><tr><th>Run / Lot</th><th>Title</th><th>Status</th><th>Model</th></tr></thead>
            <tbody>
              {data.recentRecommendations.map(r => (
                <tr key={r.id}><td><div className="cell-main">{r.runCode}</div><div className="cell-sub">{r.lotCode}</div></td>
                  <td>{r.title}</td><td><Badge status={r.status} /></td><td className="mono">{r.modelVersion || "—"}</td></tr>
              ))}
              {data.recentRecommendations.length===0 && <tr><td colSpan={4} className="empty">No recommendations yet. <Link to="/recommendations">Generate one</Link>.</td></tr>}
            </tbody>
          </table></div>
        </Card>
      </>)}
    </div>
  );
}

function Meter({ value, invert }: { value: number; invert?: boolean }) {
  const v = Math.max(0, Math.min(100, value));
  const good = invert ? v < 30 : v >= 70;
  const warn = invert ? v < 60 : v >= 40;
  const cls = good ? "good" : warn ? "warn" : "bad";
  return <div className="meter"><div className="meter-track"><div className={"meter-fill "+cls} style={{width:v+"%"}} /></div><span className="meter-val">{v.toFixed(0)}</span></div>;
}
