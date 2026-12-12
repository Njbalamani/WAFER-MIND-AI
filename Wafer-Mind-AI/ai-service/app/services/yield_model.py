from __future__ import annotations

import numpy as np

from app.schemas import DISCLAIMER, Factor, YieldFeatures, YieldResponse

MODEL_VERSION = "yield-baseline-1.0"


def predict_yield(features: YieldFeatures) -> YieldResponse:
    warnings: list[str] = []
    historical = features.historicalYieldPercent
    if historical is None:
        warnings.append("No historical product yield was available; a neutral prior was used.")
        historical = 95.0

    coverage = float(np.clip(features.inspectionCoveragePercent, 0, 100))
    completion = float(np.clip(features.processCompletionPercent, 0, 100))

    baseline = historical * 0.58 + 39.0
    defect_impact = -(features.defectDensity * 1.35)
    severity_impact = -(features.severityIndex * 2.4)
    particle_impact = -min(8.0, features.particleCount * 0.12)
    process_impact = -(features.outOfSpecRatePercent * 0.16)
    equipment_impact = -(features.equipmentRiskAverage * 0.08)
    coverage_impact = (coverage - 100) * 0.035
    completion_impact = completion * 0.02

    predicted = float(np.clip(
        baseline + defect_impact + severity_impact + particle_impact + process_impact
        + equipment_impact + coverage_impact + completion_impact,
        20.0,
        99.5,
    ))
    uncertainty = 3.0 + (100 - coverage) * 0.09 + (0.4 - min(0.4, completion / 250)) * 5
    lower = float(np.clip(predicted - uncertainty, 0, 100))
    upper = float(np.clip(predicted + uncertainty, 0, 100))
    confidence = float(np.clip(0.42 + coverage / 300 + (0.6 if historical is not None else 0), 0.35, 0.86))

    factors = [
        Factor(name="Defect density", impact=round(defect_impact, 3), direction="negative",
               explanation="More defects per wafer reduce the estimated usable die fraction."),
        Factor(name="Defect severity", impact=round(severity_impact, 3), direction="negative",
               explanation="Higher severity weights indicate greater kill probability."),
        Factor(name="Particle count", impact=round(particle_impact, 3), direction="negative",
               explanation="Particle-type defects are treated as a yield-limiting signature."),
        Factor(name="Process out-of-spec rate", impact=round(process_impact, 3), direction="negative",
               explanation="Out-of-spec process measurements signal process drift and risk."),
        Factor(name="Equipment risk", impact=round(equipment_impact, 3), direction="negative",
               explanation="High equipment risk can amplify variation and unplanned downtime."),
        Factor(name="Inspection coverage", impact=round(coverage_impact, 3), direction="positive",
               explanation="Higher inspection coverage improves estimate reliability and captures escapes."),
        Factor(name="Historical product yield", impact=round(baseline - 70, 3), direction="positive",
               explanation="Historical product performance anchors the baseline."),
    ]
    uncertainty_level = "HIGH" if confidence < 0.55 else ("MEDIUM" if confidence < 0.72 else "LOW")
    summary = (
        f"Advisory yield estimate of {predicted:.1f}% ({lower:.1f}-{upper:.1f}% interval). "
        f"This is a transparent baseline model evaluated on synthetic data only, not a validated production predictor."
    )
    return YieldResponse(
        modelVersion=MODEL_VERSION,
        predictedYieldPercent=round(predicted, 2),
        lowerBoundPercent=round(lower, 2),
        upperBoundPercent=round(upper, 2),
        confidence=round(confidence, 4),
        advisoryOnly=True,
        uncertaintyLevel=uncertainty_level,
        factors=factors,
        summary=summary,
        warnings=warnings,
        disclaimer=DISCLAIMER,
    )
