from __future__ import annotations

from collections import defaultdict
from typing import Any

import numpy as np

from app.schemas import AnomalyRequest, SensorSample

MODEL_VERSION = "sensor-anomaly-baseline-1.0"
DISCLAIMER = (
    "Statistical anomaly detection is advisory. Thresholds may require tuning per tool and sensor. "
    "Synthetic demo data is not a substitute for validated fab excursions."
)


def _robust_z(values: np.ndarray) -> np.ndarray:
    median = float(np.median(values))
    mad = float(np.median(np.abs(values - median)))
    if mad > 1e-12:
        scale = 1.4826 * mad
    else:
        scale = max(abs(median) * 1e-3, 1e-6)
    return np.clip(0.6745 * (values - median) / scale, -999, 999)


def analyze_sensor_samples(samples: list[SensorSample], equipment_code: str | None = None) -> dict[str, Any]:
    if not samples:
        return {
            "modelVersion": MODEL_VERSION,
            "equipmentCode": equipment_code,
            "anomalyScore": 0,
            "severity": "NONE",
            "anomalies": [],
            "summary": "No telemetry samples were supplied.",
            "confidence": 0,
            "disclaimer": DISCLAIMER,
        }
    grouped: dict[str, list[SensorSample]] = defaultdict(list)
    for sample in samples:
        grouped[sample.sensor].append(sample)

    anomalies: list[dict[str, Any]] = []
    sensor_summary: dict[str, Any] = {}
    max_abs_z = 0.0
    for sensor, series in grouped.items():
        values = np.array([item.value for item in series], dtype=np.float64)
        z = _robust_z(values)
        max_abs_z = max(max_abs_z, float(np.max(np.abs(z))) if len(z) else 0.0)
        flagged = np.where(np.abs(z) >= 3.5)[0]
        for index in flagged[-20:]:
            sample = series[int(index)]
            anomalies.append({
                "sensor": sensor,
                "index": int(index),
                "timestamp": sample.timestamp,
                "value": round(float(sample.value), 4),
                "zScore": round(float(z[index]), 3),
                "unit": sample.unit,
                "severity": "HIGH" if abs(float(z[index])) >= 5 else "MEDIUM",
            })
        third = max(1, len(values) // 3)
        drift = float(np.mean(values[-third:]) - np.mean(values[:third]))
        sensor_summary[sensor] = {
            "samples": len(values),
            "mean": round(float(values.mean()), 4),
            "std": round(float(values.std()), 4),
            "min": round(float(values.min()), 4),
            "max": round(float(values.max()), 4),
            "drift": round(drift, 4),
            "maxAbsZ": round(float(np.max(np.abs(z))) if len(z) else 0, 3),
        }

    anomaly_score = float(np.clip(max_abs_z / 5.5 * 100, 0, 100))
    severity = "NONE"
    if anomaly_score >= 80:
        severity = "CRITICAL"
    elif anomaly_score >= 60:
        severity = "HIGH"
    elif anomaly_score >= 35:
        severity = "MEDIUM"
    elif anomalies:
        severity = "LOW"
    sensors = ", ".join(f"{name} ({info['maxAbsZ']})" for name, info in sensor_summary.items())
    summary = (
        f"{len(anomalies)} statistical outlier(s) detected across {len(grouped)} sensor channel(s). "
        f"Maximum robust z-score {max_abs_z:.2f}. Sensor summary: {sensors}. Verify against maintenance "
        f"history and process context."
    )
    confidence = float(np.clip(0.45 + min(len(samples), 120) / 300, 0.45, 0.85))
    return {
        "modelVersion": MODEL_VERSION,
        "equipmentCode": equipment_code,
        "anomalyScore": round(anomaly_score, 2),
        "severity": severity,
        "anomalies": anomalies,
        "sensorSummary": sensor_summary,
        "summary": summary,
        "confidence": round(confidence, 3),
        "disclaimer": DISCLAIMER,
    }
