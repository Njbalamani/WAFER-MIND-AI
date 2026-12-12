from __future__ import annotations

import io
import logging
import os
import time
from typing import Any

from fastapi import FastAPI, File, Form, HTTPException, Request, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from PIL import Image, UnidentifiedImageError

from app.schemas import (
    AnomalyRequest,
    ClassificationResponse,
    EquipmentRiskRequest,
    ModelsResponse,
    PatternRequest,
    RecommendationRequest,
    RecommendationResponse,
    RiskResponse,
    YieldRequest,
    YieldResponse,
)
from app.services.anomaly import analyze_sensor_samples
from app.services.classifier import classify_image
from app.services.equipment_risk import score_risk
from app.services.patterns import analyze_patterns
from app.services.recommendations import recommend
from app.services.registry import MODELS, MODELS_DISCLAIMER
from app.services.yield_model import predict_yield

logging.basicConfig(level=os.getenv("LOG_LEVEL", "INFO"))
log = logging.getLogger("wafermind.ai")

MAX_UPLOAD_BYTES = int(os.getenv("MAX_UPLOAD_BYTES", str(15 * 1024 * 1024)))
ALLOWED_ORIGINS = [origin.strip() for origin in os.getenv("ALLOWED_ORIGINS", "http://localhost:5173").split(",") if origin.strip()]

app = FastAPI(
    title="WaferMind AI Service",
    description="Advisory baseline inference service. No production model performance is claimed.",
    version="1.0.0",
)
app.add_middleware(
    CORSMiddleware,
    allow_origins=ALLOWED_ORIGINS,
    allow_credentials=False,
    allow_methods=["GET", "POST"],
    allow_headers=["Content-Type", "Authorization"],
)


@app.middleware("http")
async def request_timer(request: Request, call_next):
    started = time.perf_counter()
    response = await call_next(request)
    elapsed_ms = (time.perf_counter() - started) * 1000
    response.headers["X-Process-Time-Ms"] = f"{elapsed_ms:.1f}"
    log.info("%s %s %s %.1fms", request.method, request.url.path, response.status_code, elapsed_ms)
    return response


@app.exception_handler(Exception)
async def unhandled_exception(request: Request, exc: Exception):
    log.exception("Unhandled error on %s", request.url.path)
    return JSONResponse(
        status_code=500,
        content={"detail": "Internal inference error. See service logs.", "status": "error"},
    )


@app.get("/health")
def health() -> dict[str, Any]:
    return {
        "status": "ok",
        "service": "wafermind-ai",
        "version": "1.0.0",
        "modelBackend": "heuristic-baseline",
        "productionValidated": False,
        "models": [model.id for model in MODELS],
    }


@app.get("/api/v1/models", response_model=ModelsResponse)
def models() -> ModelsResponse:
    return ModelsResponse(models=MODELS, disclaimer=MODELS_DISCLAIMER)


@app.post("/api/v1/inspect/classify", response_model=ClassificationResponse)
async def inspect_classify(
    file: UploadFile = File(...),
    waferId: str | None = Form(default=None),
) -> ClassificationResponse:
    body = await file.read(MAX_UPLOAD_BYTES + 1)
    if not body:
        raise HTTPException(status_code=400, detail="Uploaded image is empty.")
    if len(body) > MAX_UPLOAD_BYTES:
        raise HTTPException(status_code=413, detail="Image exceeds the configured upload limit.")
    try:
        with Image.open(io.BytesIO(body)) as probe:
            probe.verify()
        with Image.open(io.BytesIO(body)) as image:
            if image.width * image.height > 40_000_000:
                raise HTTPException(status_code=413, detail="Image resolution is too large.")
    except (UnidentifiedImageError, OSError) as exc:
        raise HTTPException(status_code=415, detail="File is not a readable image.") from exc
    try:
        result = classify_image(body, file.filename or "upload.png")
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    log.info("classify wafer=%s file=%s predicted=%s confidence=%.3f",
             waferId, file.filename, result.predictedClass, result.confidence)
    return result


@app.post("/api/v1/defects/patterns")
def defects_patterns(request: PatternRequest) -> dict[str, Any]:
    return analyze_patterns(request)


@app.post("/api/v1/yield/predict", response_model=YieldResponse)
def yield_predict(request: YieldRequest) -> YieldResponse:
    return predict_yield(request.features)


@app.post("/api/v1/process/anomaly")
def process_anomaly(request: AnomalyRequest) -> dict[str, Any]:
    return analyze_sensor_samples(request.sensorSamples, request.equipmentCode)


@app.post("/api/v1/equipment/risk", response_model=RiskResponse)
def equipment_risk(request: EquipmentRiskRequest) -> RiskResponse:
    return score_risk(request)


@app.post("/api/v1/recommendations/process", response_model=RecommendationResponse)
def process_recommendations(request: RecommendationRequest) -> RecommendationResponse:
    return recommend(request)
