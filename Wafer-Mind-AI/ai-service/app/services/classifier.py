from __future__ import annotations

import io
from typing import Any

import numpy as np
from PIL import Image, ImageFilter

from app.schemas import DISCLAIMER, ClassificationResponse, LocalizedDefect

MODEL_VERSION = "wafer-defect-baseline-1.0"
FEATURE_VERSION = "handcrafted-baseline-v1"
CLASSES = ["PARTICLE", "SCRATCH", "VOID", "RESIDUE", "NONE"]


def _components(mask: np.ndarray, max_components: int = 200) -> int:
    h, w = mask.shape
    visited = np.zeros_like(mask, dtype=bool)
    count = 0
    for y in range(h):
        for x in range(w):
            if not mask[y, x] or visited[y, x]:
                continue
            count += 1
            if count > max_components:
                return count
            stack = [(y, x)]
            visited[y, x] = True
            while stack:
                cy, cx = stack.pop()
                for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    ny, nx = cy + dy, cx + dx
                    if 0 <= ny < h and 0 <= nx < w and mask[ny, nx] and not visited[ny, nx]:
                        visited[ny, nx] = True
                        stack.append((ny, nx))
    return count


def _severity(score: float) -> str:
    if score >= 0.8:
        return "CRITICAL"
    if score >= 0.55:
        return "HIGH"
    if score >= 0.3:
        return "MEDIUM"
    return "LOW"


def _softmax(scores: dict[str, float], temperature: float = 1.25) -> dict[str, float]:
    values = np.array([scores[name] for name in CLASSES], dtype=np.float64)
    values = np.clip(values, 1e-4, None)
    exp = np.exp((values - values.max()) / temperature)
    probs = exp / exp.sum()
    return {name: round(float(prob), 4) for name, prob in zip(CLASSES, probs)}


def classify_image(data: bytes, filename: str = "upload.png") -> ClassificationResponse:
    image = Image.open(io.BytesIO(data))
    image.load()
    width, height = image.size
    warnings: list[str] = []
    if width < 64 or height < 64:
        warnings.append("Low resolution image; localization confidence is limited.")
    gray = image.convert("L")
    arr = np.asarray(gray, dtype=np.float32) / 255.0
    if arr.size == 0:
        raise ValueError("Image could not be decoded.")

    mean = float(arr.mean())
    std = float(arr.std())
    if std < 0.015:
        warnings.append("Image has very low contrast; result may be unreliable.")

    gy, gx = np.gradient(arr)
    gradient = np.sqrt(gx * gx + gy * gy)
    edge_density = float((gradient > 0.08).mean())
    structure_yy = float((gy * gy).mean())
    structure_xx = float((gx * gx).mean())
    structure_xy = float((gx * gy).mean())
    cov = np.array([[structure_xx, structure_xy], [structure_xy, structure_yy]])
    eig = np.linalg.eigvalsh(cov)
    elongation = float(np.sqrt(max(eig[1], 1e-9) / max(eig[0], 1e-9)))

    dark_ratio = float((arr < max(0.04, mean * 0.55)).mean())
    bright_threshold = min(0.98, mean + 0.22)
    bright_mask = arr > bright_threshold
    bright_ratio = float(bright_mask.mean())
    blob_count = _components(bright_mask[::4, ::4])
    dark_blob_count = _components((arr < mean * 0.5)[::4, ::4])

    smooth = np.asarray(gray.filter(ImageFilter.GaussianBlur(radius=2.0)), dtype=np.float32) / 255.0
    anomaly_map = np.abs(arr - smooth)
    anomaly_density = float((anomaly_map > 0.08).mean())
    anomaly_intensity = float(np.percentile(anomaly_map, 99))
    global_anomaly = float(np.clip(anomaly_intensity * 6 + anomaly_density * 10, 0, 1))

    scores = {
        "PARTICLE": 0.25 + bright_ratio * 6.0 + min(blob_count, 25) / 18.0 + edge_density * 0.8,
        "SCRATCH": 0.2 + edge_density * 4.2 + min(elongation, 6.0) * 0.28 + anomaly_density * 4.0,
        "VOID": 0.2 + dark_ratio * 7.0 + min(dark_blob_count, 20) / 25.0,
        "RESIDUE": 0.2 + anomaly_density * 9.0 + std * 1.8 + global_anomaly * 1.4,
        "NONE": 0.9 + (1.0 - min(1.0, anomaly_density * 12 + bright_ratio * 4 + dark_ratio * 3)) * 1.3,
    }
    probabilities = _softmax(scores)
    ranked = sorted(probabilities.items(), key=lambda item: item[1], reverse=True)
    predicted = ranked[0][0]
    confidence = ranked[0][1]
    margin = confidence - ranked[1][1]
    uncertain = confidence < 0.55 or margin < 0.08
    requires_review = confidence < 0.72 or uncertain
    anomaly_score = float(np.clip(global_anomaly + edge_density * 0.7, 0, 1))
    severity = "LOW" if predicted == "NONE" else _severity(anomaly_score)
    severity_score = round(0.05 if predicted == "NONE" else anomaly_score, 4)

    localization: list[LocalizedDefect] = []
    if predicted != "NONE":
        grid = 8
        cell_h = arr.shape[0] // grid
        cell_w = arr.shape[1] // grid
        cells: list[tuple[float, int, int]] = []
        for r in range(grid):
            for c in range(grid):
                cell = anomaly_map[r * cell_h:(r + 1) * cell_h, c * cell_w:(c + 1) * cell_w]
                if cell.size:
                    cells.append((float(cell.mean()), r, c))
        cells.sort(reverse=True)
        for intensity, r, c in cells[:6]:
            if intensity < 0.035:
                continue
            cell_conf = float(np.clip(confidence * (0.55 + intensity * 8), 0.2, 0.98))
            localization.append(
                LocalizedDefect(
                    label=predicted,
                    x=round((c + 0.5) / grid, 4),
                    y=round((r + 0.5) / grid, 4),
                    width=round(1 / grid, 4),
                    height=round(1 / grid, 4),
                    intensity=round(intensity, 4),
                    sizeMicrons=round(max(0.1, intensity * 32), 2),
                    severity=_severity(min(1.0, intensity * 7)),
                    confidence=round(cell_conf, 4),
                )
            )

    image_quality: dict[str, Any] = {
        "filename": filename,
        "width": width,
        "height": height,
        "brightness": round(mean, 4),
        "contrast": round(std, 4),
        "edgeDensity": round(edge_density, 4),
        "anomalyIntensity": round(anomaly_intensity, 4),
    }
    if edge_density < 0.004:
        warnings.append("Very few edge features detected; focus or illumination may be poor.")

    decision = "HUMAN_REVIEW" if requires_review else "ADVISORY_AUTO"
    return ClassificationResponse(
        modelVersion=MODEL_VERSION,
        featureVersion=FEATURE_VERSION,
        predictedClass=predicted,
        confidence=round(confidence, 4),
        uncertain=uncertain,
        requiresReview=requires_review,
        decision=decision,
        probabilities=probabilities,
        severity=severity,
        severityScore=severity_score,
        localization=localization,
        imageQuality=image_quality,
        warnings=warnings,
        disclaimer=DISCLAIMER,
    )
