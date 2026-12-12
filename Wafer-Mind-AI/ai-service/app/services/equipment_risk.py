from __future__ import annotations

from collections import defaultdict

import numpy as np

from app.schemas import DISCLAIMER, Driver, EquipmentRiskRequest, RiskResponse
from app.services.anomaly import _robust_z

MODEL_VERSION = "equipment-risk-baseline-1.0"


def score_risk(request: EquipmentRiskRequest) -> RiskResponse:
    grouped: dict[str, list[float]] = defaultdict(list)
    for sample in request.sensorSamples:
        grouped[sample.sensor].append(sample.value)

    drivers: list[Driver] = []
    weighted = 0.0
    sample_count = sum(len(values) for values in grouped.values())
    for sensor, values in grouped.items():
        arr = np.array(values, dtype=np.float64)
        if len(arr) < 2:
            continue
        z = _robust_z(arr)
        max_z = float(np.max(np.abs(z)))
        third = max(1, len(arr) // 3)
        drift = float(np.mean(arr[-third:]) - np.mean(arr[:third]))
        scale = float(np.std(arr)) + 1e-9
        normalized_drift = float(np.clip(abs(drift) / scale, 0, 3))
        contribution = max_z * 2.2 + normalized_drift * 4.0
        weighted += contribution
        if contribution > 3:
            direction = "elevated" if drift >= 0 else "declining"
            drivers.append(Driver(
                feature=sensor,
                contribution=round(contribution, 3),
                explanation=(f"{sensor} has max robust z-score {max_z:.2f} and a {direction} "
                             f"trend of {drift:.3f} between the first and last third of the window."),
            ))

    utilization_contribution = max(0.0, request.utilizationPercent - 75) * 0.18
    if utilization_contribution > 0:
        drivers.append(Driver(
            feature="utilization",
            contribution=round(utilization_contribution, 3),
            explanation=f"Utilization is {request.utilizationPercent:.1f}%, above the 75% monitoring threshold.",
        ))
    health_contribution = max(0.0, 85 - request.currentHealthScore) * 0.55
    if health_contribution > 0:
        drivers.append(Driver(
            feature="current health score",
            contribution=round(health_contribution, 3),
            explanation=f"Current health score {request.currentHealthScore:.1f} is below the 85 monitoring threshold.",
        ))

    raw = weighted + utilization_contribution + health_contribution
    risk = float(100 / (1 + np.exp(-(raw - 6) / 4.0)))
    confidence = float(np.clip(0.35 + min(sample_count, 200) / 260, 0.35, 0.85))
    risk_band = "LOW"
    if risk >= 80:
        risk_band = "CRITICAL"
    elif risk >= 60:
        risk_band = "HIGH"
    elif risk >= 35:
        risk_band = "MEDIUM"
    failure_probability = float(np.clip(risk / 100 * 0.35 * confidence, 0, 1))

    if risk >= 80:
        action = "Escalate immediately: inspect tool, confirm sensor health and schedule corrective maintenance."
    elif risk >= 60:
        action = "Schedule prioritized maintenance and review recent process runs for excursion impact."
    elif risk >= 35:
        action = "Increase monitoring frequency and verify sensor calibration at the next planned window."
    else:
        action = "Continue routine monitoring; no immediate maintenance action is indicated."
    if not drivers:
        drivers.append(Driver(feature="telemetry", contribution=0.0,
                              explanation="No strong degradation drivers were detected in the supplied window."))

    return RiskResponse(
        modelVersion=MODEL_VERSION,
        riskScore=round(risk, 2),
        riskBand=risk_band,
        failureProbability30d=round(failure_probability, 4),
        confidence=round(confidence, 4),
        drivers=sorted(drivers, key=lambda d: d.contribution, reverse=True)[:6],
        recommendedAction=action,
        disclaimer=DISCLAIMER,
    )
