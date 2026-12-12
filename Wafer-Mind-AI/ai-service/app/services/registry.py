from __future__ import annotations

from app.schemas import DISCLAIMER, ModelCard

MODELS = [
    ModelCard(
        id="wafer-defect-classifier",
        version="wafer-defect-baseline-1.0",
        modelType="deterministic image feature heuristic",
        status="DEMO_BASELINE",
        trainedOn="No production data. No trained weights are loaded.",
        productionValidated=False,
        documentedMetrics={},
        limitations=[
            "Not trained on labeled wafer defect data; no validated precision, recall or F1 is claimed.",
            "Should not gate production disposition without human review.",
            "Sensitive to illumination, focus, magnification and image preprocessing.",
        ],
    ),
    ModelCard(
        id="defect-pattern-analysis",
        version="defect-pattern-baseline-1.0",
        modelType="coordinate geometry heuristic",
        status="DEMO_BASELINE",
        trainedOn="Not applicable.",
        productionValidated=False,
        documentedMetrics={},
        limitations=["Describes spatial arrangement only; does not infer root cause."],
    ),
    ModelCard(
        id="yield-predictor",
        version="yield-baseline-1.0",
        modelType="transparent weighted linear heuristic",
        status="DEMO_BASELINE",
        trainedOn="Synthetic demonstration features only.",
        productionValidated=False,
        documentedMetrics={},
        limitations=["Advisory only; not a validated production yield model.", "Should be replaced with a trained model after real data validation."],
    ),
    ModelCard(
        id="sensor-anomaly",
        version="sensor-anomaly-baseline-1.0",
        modelType="robust z-score detector",
        status="DEMO_BASELINE",
        trainedOn="Not applicable (statistical baseline).",
        productionValidated=False,
        documentedMetrics={},
        limitations=["Requires tuning per sensor and tool.", "Short windows can produce false positives."],
    ),
    ModelCard(
        id="equipment-risk",
        version="equipment-risk-baseline-1.0",
        modelType="logistic risk aggregation",
        status="DEMO_BASELINE",
        trainedOn="Not trained; weights are engineering defaults.",
        productionValidated=False,
        documentedMetrics={},
        limitations=["Failure probability is illustrative and not calibrated to a real fleet."],
    ),
    ModelCard(
        id="process-recommender",
        version="process-reco-baseline-1.0",
        modelType="constraint-aware target guidance",
        status="DEMO_BASELINE",
        trainedOn="Not applicable.",
        productionValidated=False,
        documentedMetrics={},
        limitations=["Never applies changes; all suggestions require authorized human approval."],
    ),
]

MODELS_DISCLAIMER = DISCLAIMER + " All listed models are demonstration baselines."
