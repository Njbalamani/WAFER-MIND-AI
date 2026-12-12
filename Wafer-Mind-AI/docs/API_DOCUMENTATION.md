# API Documentation

WaferMind-AI exposes two HTTP APIs:

- **Backend API** (Spring Boot) — base path `/api`, requires bearer JWT except for login/health.
- **AI Service API** (FastAPI) — base path `/api/v1`, called by the backend (not by the browser).

All responses are JSON. Timestamps are ISO-8601 (`Instant`). IDs are UUIDs.

## 1. Authentication

### POST `/api/auth/login` — public

Request:

```json
{ "username": "admin", "password": "ChangeMe!123" }
```

Response `200`:

```json
{
  "token": "<jwt>",
  "tokenType": "Bearer",
  "expiresInSeconds": 28800,
  "user": {
    "id": "uuid",
    "username": "admin",
    "displayName": "System Administrator",
    "email": "admin@demo.wafermind.local",
    "role": "ADMIN",
    "enabled": true,
    "synthetic": true
  }
}
```

### GET `/api/auth/me` — authenticated
Returns the current `UserView`.

### POST `/api/auth/logout` — authenticated
Records a logout audit entry. Returns `204 No Content`.

**Authorization header** for all protected endpoints:

```
Authorization: Bearer <jwt>
```

## 2. Error Format

```json
{ "error": "code", "message": "human readable message" }
```

| HTTP | `error` examples | Meaning |
|------|------------------|---------|
| 400 | `validation_failed` | Bean/constraint validation failed |
| 401 | `unauthorized` / `invalid_credentials` | Missing/invalid token or login |
| 403 | `forbidden` | Role does not permit the action |
| 404 | `not_found` | Entity missing |
| 409 | `conflict` | Duplicate/conflicting resource |
| 413 | `file_too_large` | Upload exceeds limit |
| 429 | `rate_limited` | Per-client rate limit exceeded |
| 500 | `internal_error` | Unexpected server error |

Rate limits: 240 requests/min general, 10 requests/min for login (per client IP).

## 3. Backend Endpoint Reference

Legend: 🔓 public · 🔐 authenticated · role-restricted shown in parentheses.

### System
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/meta` | 🔐 | App name/version, demo + AI flags, synthetic count, entity counts |
| GET | `/api/ai/health` | 🔐 | Proxied AI service health |
| GET | `/api/ai/models` | 🔐 | AI model cards (cached 60s) |

### Users (Admin)
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/admin/users` | 🔐 ADMIN | List users |
| POST | `/api/admin/users` | 🔐 ADMIN | Create user |
| PATCH | `/api/admin/users/{id}` | 🔐 ADMIN | Update display name/email/role/enabled |

`UserCreateRequest`: `username`, `password`, `displayName`, `email?`, `role`.

### Audit
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/audit` | 🔐 ADMIN, QUALITY_ENGINEER | Audit entries (paged) |

### Dashboard
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/dashboard/summary` | 🔐 | KPIs, trends, distributions, recent items |

### Lots
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/lots` | 🔐 | List lots (paged) |
| GET | `/api/lots/{id}` | 🔐 | Lot detail |
| POST | `/api/lots` | 🔐 OPERATOR, PROCESS_ENGINEER, ADMIN | Create lot |
| PATCH | `/api/lots/{id}` | 🔐 OPERATOR, PROCESS_ENGINEER, ADMIN | Update status/stage/notes |
| GET | `/api/lots/{id}/quality-report` | 🔐 | Aggregated quality report |

### Wafers
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/wafers` | 🔐 | List wafers (filter by lot) |
| GET | `/api/wafers/{id}` | 🔐 | Wafer detail |
| GET | `/api/wafers/{id}/traceability` | 🔐 | Full traceability graph |

### Batches
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/batches` | 🔐 | List batches |
| GET | `/api/batches/{id}` | 🔐 | Batch detail |
| POST | `/api/batches` | 🔐 OPERATOR, PROCESS_ENGINEER, ADMIN | Create batch |
| PATCH | `/api/batches/{id}` | 🔐 OPERATOR, PROCESS_ENGINEER, ADMIN | Update status/completed qty |

### Processes & Runs
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/processes` | 🔐 | List manufacturing processes |
| GET | `/api/process-runs` | 🔐 | List process runs |
| GET | `/api/process-runs/compare` | 🔐 | Compare runs + deviations |
| GET | `/api/process-runs/{id}` | 🔐 | Run detail with parameters |
| POST | `/api/process-runs` | 🔐 OPERATOR, PROCESS_ENGINEER, ADMIN | Create run |
| PATCH | `/api/process-runs/{id}/complete` | 🔐 OPERATOR, PROCESS_ENGINEER, ADMIN | Complete run |

### Inspections
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/inspections` | 🔐 | List (filter by wafer/status, paged) |
| GET | `/api/inspections/compare?ids=` | 🔐 | Compare inspections |
| GET | `/api/inspections/patterns?waferId=` | 🔐 | Defect spatial patterns for a wafer |
| GET | `/api/inspections/images/{imageId}` | 🔐 | Serve stored image (inline) |
| GET | `/api/inspections/{id}` | 🔐 | Inspection + defects |
| POST | `/api/inspections` | 🔐 OPERATOR, QUALITY_ENGINEER, PROCESS_ENGINEER, ADMIN | Create (multipart: `waferId`, `equipmentId?`, `file`) |
| POST | `/api/inspections/{id}/reanalyze` | 🔐 QUALITY_ENGINEER, PROCESS_ENGINEER, ADMIN | Re-run AI analysis |
| PATCH | `/api/inspections/{id}/review` | 🔐 QUALITY_ENGINEER, PROCESS_ENGINEER, ADMIN | Review/disposition |

Inspection create example (curl):

```bash
curl -X POST http://localhost:8080/api/inspections \
  -H "Authorization: Bearer $TOKEN" \
  -F "waferId=<uuid>" \
  -F "file=@wafer.png"
```

### Yield
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/yield/predict` | 🔐 | Predict yield for `lotId`/`batchId`/`waferId` |
| GET | `/api/yield/predictions` | 🔐 | List predictions |
| GET | `/api/yield/predictions/{id}` | 🔐 | Prediction detail |
| GET | `/api/yield/analytics` | 🔐 | Average/trend/latest-by-lot analytics |

### Equipment & Maintenance
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/equipment` | 🔐 | List equipment |
| GET | `/api/equipment/{id}` | 🔐 | Equipment detail |
| GET | `/api/equipment/{id}/telemetry` | 🔐 | Telemetry series |
| POST | `/api/equipment/{id}/telemetry` | 🔐 MAINTENANCE_ENGINEER, PROCESS_ENGINEER, ADMIN | Ingest telemetry batch |
| POST | `/api/equipment/{id}/assess-risk` | 🔐 MAINTENANCE_ENGINEER, PROCESS_ENGINEER, ADMIN | Run AI risk assessment |
| GET | `/api/equipment/{id}/anomalies` | 🔐 | AI anomaly detection over window |
| GET | `/api/maintenance` | 🔐 | List maintenance records |
| POST | `/api/equipment/{id}/maintenance` | 🔐 MAINTENANCE_ENGINEER, ADMIN | Create maintenance record |
| PATCH | `/api/maintenance/{id}` | 🔐 MAINTENANCE_ENGINEER, ADMIN | Update maintenance record |

### Quality Incidents
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/incidents` | 🔐 | List incidents |
| GET | `/api/incidents/{id}` | 🔐 QUALITY_ENGINEER, OPERATOR, ADMIN | Incident detail |
| POST | `/api/incidents` | 🔐 QUALITY_ENGINEER, OPERATOR, ADMIN | Open incident |
| PATCH | `/api/incidents/{id}` | 🔐 QUALITY_ENGINEER, ADMIN | Update incident lifecycle |

### Recommendations
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/recommendations` | 🔐 | List recommendations |
| GET | `/api/recommendations/{id}` | 🔐 | Recommendation detail |
| POST | `/api/recommendations/generate` | 🔐 PROCESS_ENGINEER, ADMIN | Generate bounded suggestions |
| POST | `/api/recommendations/{id}/submit` | 🔐 PROCESS_ENGINEER, ADMIN | Submit for approval |
| POST | `/api/recommendations/{id}/decision` | 🔐 PROCESS_ENGINEER, ADMIN | Approve/reject/implement |

## 4. AI Service Endpoint Reference

Base URL default `http://localhost:8000`. Called by the backend AI client.

| Method | Path | Description |
|--------|------|-------------|
| GET | `/health` | Status, version, backend, model list |
| GET | `/api/v1/models` | Model cards + disclaimer |
| POST | `/api/v1/inspect/classify` | Multipart `file` (+ optional `waferId`) image classification |
| POST | `/api/v1/defects/patterns` | Defect coordinate pattern analysis |
| POST | `/api/v1/yield/predict` | Yield prediction from features |
| POST | `/api/v1/process/anomaly` | Sensor anomaly detection |
| POST | `/api/v1/equipment/risk` | Equipment risk scoring |
| POST | `/api/v1/recommendations/process` | Bounded process recommendations |

### Yield predict example

```json
{
  "features": {
    "lotQuantity": 25,
    "waferCount": 25,
    "defectDensity": 1.8,
    "severityIndex": 1.2,
    "particleCount": 14,
    "outOfSpecRatePercent": 4.0,
    "equipmentRiskAverage": 22,
    "inspectionCoveragePercent": 88,
    "processCompletionPercent": 90,
    "historicalYieldPercent": 96.5
  }
}
```

Response shape:

```json
{
  "modelVersion": "yield-baseline-1.0",
  "predictedYieldPercent": 92.4,
  "lowerBoundPercent": 89.1,
  "upperBoundPercent": 95.7,
  "confidence": 0.73,
  "advisoryOnly": true,
  "uncertaintyLevel": "MEDIUM",
  "factors": [{ "name": "Defect density", "impact": -2.43, "direction": "negative", "explanation": "..." }],
  "summary": "Advisory yield estimate ...",
  "warnings": [],
  "disclaimer": "Baseline heuristic model ..."
}
```

### Equipment risk request example

```json
{
  "equipmentCode": "ETCH-01",
  "equipmentType": "ETCH",
  "utilizationPercent": 82,
  "currentHealthScore": 71,
  "sensorSamples": [
    { "sensor": "chamber_temp", "timestamp": "2026-01-01T10:00:00Z", "value": 201.4, "unit": "C" },
    { "sensor": "chamber_temp", "timestamp": "2026-01-01T10:05:00Z", "value": 206.9, "unit": "C" }
  ]
}
```

## 5. AI Error Responses

| HTTP | Meaning |
|------|---------|
| 400 | Empty upload |
| 413 | Too large / resolution cap |
| 415 | Unreadable image |
| 422 | Decodable but unsupported input |
| 500 | Internal inference error (generic, logged server-side) |

Every AI payload includes a **disclaimer** and `productionValidated: false` in the model cards. Treat all outputs as advisory.
