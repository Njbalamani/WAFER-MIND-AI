from __future__ import annotations

import math
from typing import Any

import numpy as np

from app.schemas import DefectInput, PatternRequest

MODEL_VERSION = "defect-pattern-baseline-1.0"
DISCLAIMER = (
    "Pattern analysis is a heuristic description of the supplied coordinates. It does not establish "
    "a root cause and must be reviewed by a process or quality engineer."
)


def _clusters(defects: list[DefectInput]) -> list[dict[str, Any]]:
    remaining = list(defects)
    clusters: list[list[DefectInput]] = []
    while remaining:
        seed = remaining.pop()
        group = [seed]
        changed = True
        while changed:
            changed = False
            for defect in list(remaining):
                if any(math.dist((defect.x, defect.y), (g.x, g.y)) < 0.14 for g in group):
                    group.append(defect)
                    remaining.remove(defect)
                    changed = True
        clusters.append(group)
    return [
        {
            "x": round(float(np.mean([d.x for d in group])), 4),
            "y": round(float(np.mean([d.y for d in group])), 4),
            "count": len(group),
            "defectTypes": sorted({(d.defectType or "UNKNOWN") for d in group}),
        }
        for group in sorted(clusters, key=len, reverse=True)
    ]


def analyze_patterns(request: PatternRequest) -> dict[str, Any]:
    defects = request.defects
    if not defects:
        return {
            "waferId": request.waferId,
            "modelVersion": MODEL_VERSION,
            "patternType": "NONE",
            "confidence": 0.95,
            "clusters": [],
            "summary": "No defect coordinates were supplied.",
            "evidence": ["Zero defects in the request."],
            "disclaimer": DISCLAIMER,
        }

    coords = np.array([[d.x, d.y] for d in defects], dtype=np.float64)
    center = np.array([0.5, 0.5])
    radii = np.linalg.norm(coords - center, axis=1)
    mean_radius = float(radii.mean())
    edge_fraction = float((radii > 0.6).mean())
    center_fraction = float((radii < 0.25).mean())
    centered = coords - coords.mean(axis=0)
    if len(coords) >= 2:
        cov = np.cov(centered.T)
        eig = np.linalg.eigvalsh(cov)
        aspect = float(np.sqrt(max(eig[1], 1e-9) / max(eig[0], 1e-9)))
        angles = np.arctan2(centered[:, 1], centered[:, 0])
        resultant = float(np.abs(np.mean(np.exp(1j * angles))))
    else:
        aspect = 0.0
        resultant = 0.0

    clusters = _clusters(defects)
    pattern = "RANDOM"
    if center_fraction >= 0.6:
        pattern = "CENTER_CLUSTER"
    elif edge_fraction >= 0.6:
        pattern = "EDGE_CLUSTER"
    elif aspect >= 2.2 and len(defects) >= 4:
        pattern = "STREAK"
    elif resultant >= 0.65 and len(defects) >= 5:
        pattern = "DIRECTIONAL"
    elif 0.45 <= mean_radius <= 0.8 and len(defects) >= 6:
        pattern = "RING"
    elif len(clusters) == 1 and len(defects) >= 3:
        pattern = "LOCALIZED_CLUSTER"

    confidence = float(np.clip(0.5 + min(len(defects), 20) * 0.015 + (resultant * 0.1), 0.5, 0.88))
    evidence = [
        f"{len(defects)} defects analysed on wafer {request.waferId or 'unknown'}",
        f"Mean radial distance {mean_radius:.3f}; edge fraction {edge_fraction:.2f}; center fraction {center_fraction:.2f}",
        f"Orientation concentration {resultant:.2f}; spatial elongation {aspect:.2f}",
        f"Largest spatial cluster contains {clusters[0]['count']} defect(s)",
    ]
    summary = (
        f"Heuristic pattern classification: {pattern}. This is a coordinate-based description only, "
        f"with {confidence:.0%} heuristic confidence. Engineers should verify against wafer maps and process history."
    )
    return {
        "waferId": request.waferId,
        "modelVersion": MODEL_VERSION,
        "patternType": pattern,
        "confidence": round(confidence, 4),
        "clusters": clusters[:5],
        "summary": summary,
        "evidence": evidence,
        "disclaimer": DISCLAIMER,
    }
