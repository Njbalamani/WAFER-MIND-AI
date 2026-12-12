import React, { useEffect, useState } from "react";
import { api } from "../api/client";
import type { LotView, YieldAnalytics, YieldPredictionView } from "../types";
import { Card, Err, fmtPct, fmtDate } from "../components/ui";
import { Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis, CartesianGrid } from "recharts";

export function YieldPage() {
  const [lots, setLots] = useState<LotView[]>([]);
  const [lotId, setLotId] = useState("");
  const [analytics, setAnalytics] = useState<YieldAnalytics | null>(null);
  const [preds, setPreds] = useState<YieldPredictionView[]>([]);
  const [err, setErr] = useState<any>(null);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<string | null>(null);
  const load = () => {
    api.get<YieldAnalytics>("/api/yield/analytics").then(setAnalytics).catch(()=>{});
    api.get<YieldPredictionView[]>("/api/yield/predictions").then(setPreds).catch(()=>{});
    api.get<LotView[]>("/api/lots").then(setLots).catch(setErr);
  };
  useEffect(() => { load(); }, []);
  const predict = async () => {
    if (!lotId) return; setBusy(true); setErr(null); setMsg(null);
    try { const r = await api.post<YieldPredictionView>("/api/yield/predict", { lotId }); setMsg(`Prediction created: ${fmtPct(r.predictedYield)} (${r.modelVersion})`); load(); }
    catch(e:any){ setErr(e); } finally { setBusy(false); }
  };
  return (
    <div className="page">
      <div className="page-head">
        <div><div className="eyebrow">Forecasting</div><h1>Yield intelligence</h1><p className="muted">Advisory yield predictions with confidence bounds. Not a production guarantee.</p></div>
      </div>
      <Err error={err} /> {msg && <div className="ok-banner">{msg}</div>}
      <div className="stats-grid">
        <div className="stat"><div className="stat-label">Average predicted yield</div><div className="stat-value">{fmtPct(analytics?.averagePredictedYield ?? null)}</div></div>
        <div className="stat"><div className="stat-label">Total predictions</div><div className="stat-value">{analytics?.predictionCount ?? "—"}</div></div>
        <div className="stat span-2">
          <div className="stat-label">Run prediction for a lot</div>
          <div className="inline-form">
            <select value={lotId} onChange={e=>setLotId(e.target.value)}>
              <option value="">Select lot…</option>
              {lots.map(l => <option key={l.id} value={l.id}>{l.lotCode} — {l.productName}</option>)}
            </select>
            <button className="btn btn-primary" disabled={!lotId || busy} onClick={predict}>{busy?"Predicting…":"Predict yield"}</button>
          </div>
        </div>
      </div>
      <Card title="Yield trend">
        {!analytics || analytics.trend.length===0 ? <div className="empty">No prediction trend yet.</div> :
        <div style={{width:"100%", height:280}}>
          <ResponsiveContainer>
            <LineChart data={analytics.trend} margin={{top:10,right:20,left:0,bottom:0}}>
              <CartesianGrid stroke="rgba(255,255,255,0.06)" vertical={false} />
              <XAxis dataKey="label" tick={{fill:"#8a93a3", fontSize:12}} axisLine={false} tickLine={false} />
              <YAxis domain={[0,100]} tick={{fill:"#8a93a3", fontSize:12}} axisLine={false} tickLine={false} unit="%" />
              <Tooltip contentStyle={{background:"#141a22", border:"1px solid #2a3340", borderRadius:8, color:"#e8ecf1"}} formatter={(v:any)=>Number(v).toFixed(1)+"%"} />
              <Line type="monotone" dataKey="lowerBound" stroke="#5aa2ff" strokeDasharray="4 4" dot={false} name="Lower bound" />
              <Line type="monotone" dataKey="predictedYield" stroke="#3dd6a3" strokeWidth={2} dot={{r:3}} name="Predicted" />
              <Line type="monotone" dataKey="upperBound" stroke="#5aa2ff" strokeDasharray="4 4" dot={false} name="Upper bound" />
            </LineChart>
          </ResponsiveContainer>
        </div>}
      </Card>
      <Card title={`Predictions (${preds.length})`}>
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Lot / Wafer</th><th>Predicted</th><th>Bounds</th><th>Confidence</th><th>Model</th><th>When</th></tr></thead>
          <tbody>
            {preds.map(p => (
              <tr key={p.id}>
                <td><div className="cell-main">{p.lotCode || "—"}</div><div className="cell-sub">{p.waferCode || p.batchCode || ""}</div></td>
                <td className="stat-inline">{fmtPct(p.predictedYield)}</td>
                <td className="cell-sub">{fmtPct(p.lowerBound)} – {fmtPct(p.upperBound)}</td>
                <td>{fmtPct(p.confidence*100,0)}</td>
                <td className="mono">{p.modelVersion}{p.advisoryOnly && <span className="chip-syn">advisory</span>}</td>
                <td className="cell-sub">{fmtDate(p.createdAt)}</td>
              </tr>
            ))}
            {preds.length===0 && <tr><td colSpan={6} className="empty">No predictions yet.</td></tr>}
          </tbody>
        </table></div>
      </Card>
    </div>
  );
}
