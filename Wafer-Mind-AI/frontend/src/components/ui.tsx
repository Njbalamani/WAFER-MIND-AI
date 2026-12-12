import React from "react";

export function Stat({ label, value, tone, sub }: { label: string; value: React.ReactNode; tone?: string; sub?: string }) {
  return (
    <div className={"stat " + (tone || "")}>
      <div className="stat-label">{label}</div>
      <div className="stat-value">{value}</div>
      {sub && <div className="stat-sub">{sub}</div>}
    </div>
  );
}

export function Card({ title, right, children, className }: { title?: string; right?: React.ReactNode; children: React.ReactNode; className?: string }) {
  return (
    <div className={"card " + (className || "")}>
      {(title || right) && <div className="card-head"><h3>{title}</h3><div>{right}</div></div>}
      {children}
    </div>
  );
}

export function Badge({ status }: { status: string }) {
  const s = (status || "").toUpperCase();
  const tone = /COMPLETED|RESOLVED|APPROVED|ACTIVE|REVIEWED|AI_COMPLETE|OK/.test(s) ? "good"
    : /OPEN|PENDING|RUNNING|IN_PROGRESS|NEEDS_REVIEW|DRAFT|MEDIUM|IDLE|PLANNED/.test(s) ? "warn"
    : /DOWN|SCRAPPED|QUARANTINED|CRITICAL|HIGH|REJECTED|UNAVAILABLE|HOLD|ON_HOLD/.test(s) ? "bad" : "neutral";
  return <span className={"badge badge-" + tone}>{s.replace(/_/g, " ")}</span>;
}

export function Empty({ text }: { text: string }) { return <div className="empty">{text}</div>; }
export function Err({ error }: { error: any }) {
  if (!error) return null;
  const msg = typeof error === "string" ? error : (error.message || "Something went wrong");
  return <div className="error-banner">{msg}</div>;
}
export function fmtDate(v?: string) {
  if (!v) return "—";
  const d = new Date(v); return isNaN(d.getTime()) ? v : d.toLocaleString();
}
export function fmtPct(v?: number | null, digits=1) { return v == null ? "—" : `${Number(v).toFixed(digits)}%`; }
