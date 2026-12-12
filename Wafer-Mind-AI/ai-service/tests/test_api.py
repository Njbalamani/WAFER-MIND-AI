from __future__ import annotations

import io

import pytest
from fastapi.testclient import TestClient
from PIL import Image, ImageDraw

from app.main import app

client = TestClient(app)


def wafer_png(defect: bool = False) -> bytes:
    image = Image.new("RGB", (192, 192), (20, 24, 28))
    draw = ImageDraw.Draw(image)
    draw.ellipse((18, 18, 174, 174), fill=(60, 65, 70), outline=(140, 150, 160))
    if defect:
        for i in range(10):
            x, y = 50 + i * 9, 80 + (i % 3) * 12
            draw.ellipse((x, y, x + 5, y + 5), fill=(225, 225, 225))
    buffer = io.BytesIO()
    image.save(buffer, format="PNG")
    return buffer.getvalue()


def test_health_and_models() -> None:
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"
    models = client.get("/api/v1/models").json()
    assert len(models["models"]) >= 5
    assert all(model["productionValidated"] is False for model in models["models"])


def test_classify_image_contract() -> None:
    response = client.post(
        "/api/v1/inspect/classify",
        files={"file": ("wafer.png", wafer_png(True), "image/png")},
        data={"waferId": "WF-TEST-1"},
    )
    assert response.status_code == 200, response.text
    body = response.json()
    expected = {
        "modelVersion", "featureVersion", "predictedClass", "confidence", "uncertain",
        "requiresReview", "decision", "probabilities", "severity", "severityScore",
        "localization", "imageQuality", "warnings", "disclaimer",
    }
    assert expected.issubset(body.keys())
    assert 0 <= body["confidence"] <= 1
    assert abs(sum(body["probabilities"].values()) - 1) < 0.01
    assert body["decision"] in {"HUMAN_REVIEW", "ADVISORY_AUTO"}
    assert "not trained" in body["disclaimer"].lower()


def test_classify_rejects_non_image() -> None:
    response = client.post(
        "/api/v1/inspect/classify",
        files={"file": ("bad.txt", b"not an image", "text/plain")},
    )
    assert response.status_code in {415, 422}


def test_yield_prediction_bounds_and_factors() -> None:
    payload = {
        "features": {
            "lotQuantity": 25,
            "waferCount": 25,
            "defectDensity": 2.4,
            "severityIndex": 1.6,
            "particleCount": 14,
            "outOfSpecRatePercent": 12,
            "equipmentRiskAverage": 45,
            "equipmentHealthAverage": 72,
            "inspectionCoveragePercent": 60,
            "processCompletionPercent": 82,
            "historicalYieldPercent": 94,
            "syntheticInputs": True,
        }
    }
    response = client.post("/api/v1/yield/predict", json=payload)
    assert response.status_code == 200, response.text
    body = response.json()
    assert 20 <= body["predictedYieldPercent"] <= 99.5
    assert body["lowerBoundPercent"] <= body["predictedYieldPercent"] <= body["upperBoundPercent"]
    assert body["advisoryOnly"] is True
    assert body["factors"]
    assert body["modelVersion"].startswith("yield-baseline")


def test_yield_without_history_warns() -> None:
    response = client.post("/api/v1/yield/predict", json={"features": {"waferCount": 10}})
    body = response.json()
    assert response.status_code == 200
    assert body["warnings"]
    assert body["uncertaintyLevel"] in {"LOW", "MEDIUM", "HIGH"}


def test_anomaly_flags_spike() -> None:
    values = [1.0] * 40 + [9.5, 9.8] + [1.0] * 4
    samples = [{"sensor": "temperature", "value": value, "unit": "C"} for value in values]
    response = client.post("/api/v1/process/anomaly", json={"equipmentCode": "EQP-TEST", "sensorSamples": samples})
    assert response.status_code == 200
    body = response.json()
    assert body["anomalyScore"] > 50
    assert body["anomalies"]
    assert body["severity"] in {"LOW", "MEDIUM", "HIGH", "CRITICAL"}


def test_equipment_risk_contract() -> None:
    samples = []
    for index in range(30):
        samples.append({"sensor": "vibration", "value": 0.4 + index * 0.05, "unit": "mm/s"})
        samples.append({"sensor": "temperature", "value": 70 + (index % 3) * 0.2, "unit": "C"})
    response = client.post("/api/v1/equipment/risk", json={
        "equipmentCode": "EQP-TEST",
        "utilizationPercent": 92,
        "currentHealthScore": 64,
        "sensorSamples": samples,
    })
    assert response.status_code == 200
    body = response.json()
    assert 0 <= body["riskScore"] <= 100
    assert body["riskBand"] in {"LOW", "MEDIUM", "HIGH", "CRITICAL"}
    assert body["drivers"]
    assert body["disclaimer"]


def test_recommendations_respect_bounds() -> None:
    response = client.post("/api/v1/recommendations/process", json={
        "processCode": "ETCH-01",
        "currentParameters": {"temperature": 120, "pressure": 2.0},
        "targets": {"temperature": 140, "pressure": 2.3},
        "constraints": {
            "temperature": {"min": 100, "max": 130},
            "pressure": {"min": 1.5, "max": 2.5},
        },
    })
    assert response.status_code == 200
    body = response.json()
    assert body["approvalRequired"] is True
    assert body["recommendations"]
    for item in body["recommendations"]:
        assert item["withinConstraints"] is True
        assert item["bounds"]["min"] <= item["recommendedValue"] <= item["bounds"]["max"]


def test_patterns_and_empty_request() -> None:
    response = client.post("/api/v1/defects/patterns", json={
        "waferId": "WF-TEST-2",
        "defects": [
            {"defectType": "PARTICLE", "x": 0.52, "y": 0.51, "sizeMicrons": 12},
            {"defectType": "PARTICLE", "x": 0.55, "y": 0.53, "sizeMicrons": 9},
            {"defectType": "PARTICLE", "x": 0.50, "y": 0.56, "sizeMicrons": 14},
        ],
    })
    assert response.status_code == 200
    body = response.json()
    assert body["patternType"]
    assert body["clusters"]

    empty = client.post("/api/v1/defects/patterns", json={"defects": []})
    assert empty.json()["patternType"] == "NONE"
