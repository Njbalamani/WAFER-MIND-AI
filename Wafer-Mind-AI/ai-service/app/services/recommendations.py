from __future__ import annotations

from typing import Any

from app.schemas import DISCLAIMER, RecommendationItem, RecommendationRequest, RecommendationResponse

MODEL_VERSION = "process-reco-baseline-1.0"


def _bounds_for(parameter: str, current: float, constraints: Any) -> tuple[float, float]:
    lower = current - abs(current) * 0.1
    upper = current + abs(current) * 0.1
    if isinstance(constraints, dict):
        bound = constraints.get(parameter)
        if isinstance(bound, dict):
            if isinstance(bound.get("min"), (int, float)):
                lower = float(bound["min"])
            if isinstance(bound.get("max"), (int, float)):
                upper = float(bound["max"])
        elif isinstance(constraints.get("min"), (int, float)) and isinstance(constraints.get("max"), (int, float)):
            lower = float(constraints["min"])
            upper = float(constraints["max"])
    return lower, upper


def recommend(request: RecommendationRequest) -> RecommendationResponse:
    targets = request.targets if isinstance(request.targets, dict) else {}
    recommendations: list[RecommendationItem] = []

    for parameter, target in targets.items():
        if not isinstance(target, (int, float)):
            continue
        current = request.currentParameters.get(parameter)
        if current is None:
            continue
        target_value = float(target)
        if abs(current - target_value) <= max(1e-6, abs(target_value) * 0.01):
            continue
        lower, upper = _bounds_for(parameter, current, request.constraints)
        if lower > upper:
            lower, upper = min(lower, upper), max(lower, upper)
        proposed = min(upper, max(lower, target_value))
        within = lower <= proposed <= upper
        if not within or abs(proposed - current) < 1e-9:
            continue
        direction = "increase" if proposed > current else "decrease"
        gap = abs(target_value - current)
        recommendations.append(RecommendationItem(
            parameter=parameter,
            currentValue=round(current, 4),
            recommendedValue=round(proposed, 4),
            unit="unit",
            reason=(f"Move {parameter} {direction} toward the configured target. The proposal is clamped to the "
                    f"supplied/guardrail bounds [{lower:.4f}, {upper:.4f}]."),
            expectedImpact=(
                "Directional improvement expected; estimated yield effect is not validated. "
                f"Relative target gap is {gap / max(abs(target_value), 1e-9):.1%}."
            ),
            bounds={"min": round(lower, 4), "max": round(upper, 4)},
            evidence=[
                f"Current measured value: {current}",
                f"Configured target: {target_value}",
                f"Safety and request constraints: min={lower}, max={upper}",
                "Human approval is mandatory before any parameter change.",
            ],
            withinConstraints=within,
        ))
        if len(recommendations) >= 3:
            break

    if recommendations:
        summary = (f"{len(recommendations)} bounded parameter suggestion(s) generated for "
                   f"{request.processCode or 'the process'}. No changes have been applied.")
    else:
        summary = ("No actionable parameter adjustments were identified. Values may already be within target "
                   "tolerance, targets may be missing, or constraints may prevent safe movement.")
    return RecommendationResponse(
        modelVersion=MODEL_VERSION,
        summary=summary,
        approvalRequired=True,
        recommendations=recommendations,
        disclaimer=DISCLAIMER,
    )
