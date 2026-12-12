from __future__ import annotations

from typing import Any, Literal

from pydantic import BaseModel, Field


DISCLAIMER = (
    "Baseline heuristic model provided for engineering demonstration. It was not trained or "
    "validated on a production semiconductor dataset. Predictions are advisory, may be wrong, "
    "and require qualified human review."
)


class LocalizedDefect(BaseModel):
    label: str
    x: float = Field(ge=0, le=1)
    y: float = Field(ge=0, le=1)
    width: float = Field(ge=0, le=1)
    height: float = Field(ge=0, le=1)
    intensity: float = Field(ge=0)
    sizeMicrons: float = Field(ge=0)
    severity: str
    confidence: float = Field(ge=0, le=1)


class ClassificationResponse(BaseModel):
    modelVersion: str
    featureVersion: str
    predictedClass: str
    confidence: float
    uncertain: bool
    requiresReview: bool
    decision: str
    probabilities: dict[str, float]
    severity: str
    severityScore: float
    localization: list[LocalizedDefect]
    imageQuality: dict[str, Any]
    warnings: list[str]
    disclaimer: str = DISCLAIMER


class DefectInput(BaseModel):
    defectType: str | None = None
    x: float = Field(ge=0, le=1)
    y: float = Field(ge=0, le=1)
    sizeMicrons: float = Field(default=0, ge=0)
    severity: str | None = None
    confidence: float | None = Field(default=None, ge=0, le=1)


class PatternRequest(BaseModel):
    waferId: str | None = None
    defects: list[DefectInput] = Field(default_factory=list)


class YieldFeatures(BaseModel):
    lotQuantity: int = Field(default=25, ge=1, le=1000)
    waferCount: int = Field(default=25, ge=1, le=1000)
    defectDensity: float = Field(default=0, ge=0, le=1000)
    severityIndex: float = Field(default=0, ge=0, le=4)
    particleCount: float = Field(default=0, ge=0)
    outOfSpecRatePercent: float = Field(default=0, ge=0, le=100)
    equipmentRiskAverage: float = Field(default=0, ge=0, le=100)
    equipmentHealthAverage: float = Field(default=100, ge=0, le=100)
    inspectionCoveragePercent: float = Field(default=0, ge=0, le=100)
    processCompletionPercent: float = Field(default=0, ge=0, le=100)
    historicalYieldPercent: float | None = Field(default=None, ge=0, le=100)
    stage: str | None = None
    productCode: str | None = None
    syntheticInputs: bool = False


class YieldRequest(BaseModel):
    features: YieldFeatures


class Factor(BaseModel):
    name: str
    impact: float
    direction: Literal["positive", "negative", "neutral"]
    explanation: str


class YieldResponse(BaseModel):
    modelVersion: str
    predictedYieldPercent: float
    lowerBoundPercent: float
    upperBoundPercent: float
    confidence: float
    advisoryOnly: bool
    uncertaintyLevel: str
    factors: list[Factor]
    summary: str
    warnings: list[str]
    disclaimer: str = DISCLAIMER


class SensorSample(BaseModel):
    sensor: str
    timestamp: str | None = None
    value: float
    unit: str | None = None
    status: str | None = None


class AnomalyRequest(BaseModel):
    equipmentCode: str | None = None
    sensorSamples: list[SensorSample] = Field(default_factory=list)


class EquipmentRiskRequest(BaseModel):
    equipmentCode: str
    equipmentType: str | None = None
    utilizationPercent: float = Field(default=0, ge=0, le=100)
    currentHealthScore: float = Field(default=100, ge=0, le=100)
    sensorSamples: list[SensorSample] = Field(default_factory=list)


class Driver(BaseModel):
    feature: str
    contribution: float
    explanation: str


class RiskResponse(BaseModel):
    modelVersion: str
    riskScore: float = Field(ge=0, le=100)
    riskBand: str
    failureProbability30d: float = Field(ge=0, le=1)
    confidence: float = Field(ge=0, le=1)
    drivers: list[Driver]
    recommendedAction: str
    disclaimer: str = DISCLAIMER


class RecommendationRequest(BaseModel):
    processCode: str | None = None
    processName: str | None = None
    processRunId: str | None = None
    lotCode: str | None = None
    stage: str | None = None
    currentParameters: dict[str, float] = Field(default_factory=dict)
    targets: Any = None
    constraints: Any = None
    recentYieldPercent: float | None = Field(default=None, ge=0, le=100)
    equipmentHealth: float | None = Field(default=None, ge=0, le=100)
    approvalRequired: bool = True


class RecommendationItem(BaseModel):
    parameter: str
    currentValue: float
    recommendedValue: float
    unit: str
    reason: str
    expectedImpact: str
    bounds: dict[str, Any]
    evidence: list[str]
    withinConstraints: bool


class RecommendationResponse(BaseModel):
    modelVersion: str
    summary: str
    approvalRequired: bool
    recommendations: list[RecommendationItem]
    disclaimer: str = DISCLAIMER


class ModelCard(BaseModel):
    id: str
    version: str
    modelType: str
    status: str
    trainedOn: str
    productionValidated: bool
    documentedMetrics: dict[str, Any]
    limitations: list[str]


class ModelsResponse(BaseModel):
    models: list[ModelCard]
    disclaimer: str
