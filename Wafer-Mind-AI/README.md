<div align="center">

# WaferMind-AI — Technical Documentation

**Semiconductor Manufacturing Intelligence, Wafer Traceability & Yield Analytics**

[![License: MIT](https://img.shields.io/badge/License-MIT-22c55e.svg)](./LICENSE)
[![Backend](https://img.shields.io/badge/backend-Spring%20Boot%203.4.5-6DB33F.svg)]()
[![Frontend](https://img.shields.io/badge/frontend-React%2018%20%2B%20Vite-61DAFB.svg)]()
[![AI](https://img.shields.io/badge/ai-FastAPI-009688.svg)]()
[![Java](https://img.shields.io/badge/java-21-orange.svg)]()
[![Python](https://img.shields.io/badge/python-3.12-3777AB.svg)]()

</div>

---

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [Problem Domain](#2-problem-domain)
3. [Problem Statement](#3-problem-statement)
4. [Project Objectives](#4-project-objectives)
5. [Proposed Solution](#5-proposed-solution)
6. [Feature Descriptions](#6-feature-descriptions)
7. [Technology Stack](#7-technology-stack)
8. [System Architecture](#8-system-architecture)
9. [Frontend Architecture](#9-frontend-architecture)
10. [Backend Architecture](#10-backend-architecture)
11. [Database Architecture](#11-database-architecture)
12. [AI/ML Architecture](#12-aiml-architecture)
13. [Wafer Inspection Workflow](#13-wafer-inspection-workflow)
14. [Defect Detection Workflow](#14-defect-detection-workflow)
15. [Image Processing Pipeline](#15-image-processing-pipeline)
16. [Semiconductor Manufacturing Integration](#16-semiconductor-manufacturing-integration)
17. [Quality Control Modules](#17-quality-control-modules)
18. [Production Monitoring](#18-production-monitoring)
19. [Analytics and Reporting](#19-analytics-and-reporting)
20. [Module Descriptions](#20-module-descriptions)
21. [User Roles and Permissions](#21-user-roles-and-permissions)
22. [Data Flow](#22-data-flow)
23. [API Documentation](#23-api-documentation)
24. [Database Design](#24-database-design)
25. [Installation Prerequisites](#25-installation-prerequisites)
26. [Environment Configuration](#26-environment-configuration)
27. [Step-by-Step Installation](#27-step-by-step-installation)
28. [Running the Application](#28-running-the-application)
29. [Testing Instructions](#29-testing-instructions)
30. [Deployment Instructions](#30-deployment-instructions)
31. [Security Considerations](#31-security-considerations)
32. [Error Handling](#32-error-handling)
33. [Troubleshooting](#33-troubleshooting)
34. [Future Enhancements](#34-future-enhancements)
35. [Contribution Guidelines](#35-contribution-guidelines)
36. [Author](#36-author)
37. [License](#37-license)

---

## 1. Project Overview

WaferMind-AI is a three-tier application for semiconductor fabrication operations. It unifies lot genealogy, process execution, image-based inspection, equipment health and yield analytics into one auditable product, and exposes a separate Python inference service for advisory AI capabilities.

The repository contains three deployable components:

| Component | Path | Runtime | Port (default) |
|-----------|------|---------|----------------|
| Frontend SPA | `frontend/` | Node / browser | `5173` (dev) |
| Backend API | `backend/` | Java 21 / Spring Boot | `8080` |
| AI service | `ai-service/` | Python 3.12 / FastAPI | `8000` |

Supporting directories: `docs/` (architecture, design, API, deployment) and `scripts/` (local screenshot / proxy helpers).

---

## 2. Problem Domain

A wafer fab operates as a chain of tightly coupled stages — raw wafer preparation, lithography, etch, deposition, CMP, inspection and completion. Each stage produces records: process parameters, tool telemetry, inspection imagery and defect maps. Correlating these records with yield outcomes is the core intellectual challenge of **yield engineering**.

Typical pain points in fragmented tooling include:

- Lot genealogy is split across systems, complicating root-cause analysis.
- Inspection results are disconnected from process context and equipment health.
- Yield and equipment predictions are opaque "black boxes" with no review path.
- Quality incidents and corrective actions are tracked outside the operational record.

---

## 3. Problem Statement

> How can we provide a single, traceable and auditable operational record for wafer manufacturing, and layer *advisory, explainable and human-gated* AI on top of it — without overstating model capability or enabling unsafe automation?

---

## 4. Project Objectives

1. **Unify** lot, wafer, batch, process, inspection, defect, equipment, incident and yield data in one relational model.
2. **Trace** any wafer end-to-end through batches, process runs, inspections, predictions, incidents and audit history.
3. **Assist** inspection with image classification that is explicitly advisory and reviewable.
4. **Explain** yield estimates through transparent factor contributions and confidence bounds.
5. **Monitor** equipment using telemetry-based anomaly detection and risk scoring.
6. **Guard** process optimization with bounded, constraint-aware, approval-gated recommendations.
7. **Govern** the platform with authentication, role-based authorization, rate limiting and an audit trail.

---

## 5. Proposed Solution

WaferMind-AI implements the mapping *lot → wafer → batch → process run → inspection → defect → yield → incident* as first-class JPA entities. The Spring Boot backend owns this state and orchestrates calls to the FastAPI service. The React SPA provides role-aware screens for every domain. AI responses are persisted alongside the operational record so that humans can review, approve or reject them.

---

## 6. Feature Descriptions

### Authentication & Authorization
Stateless JWT authentication. Users authenticate against `POST /api/auth/login` and receive a bearer token containing user id, role and display name. Every `/api/**` route requires authentication; privileged mutations additionally require a role (see [§21](#21-user-roles-and-permissions)).

### User Administration
`ADMIN` users can list, create and patch users (display name, email, role, enabled flag). Seeded demo users cover every role.

### Lots, Wafers & Batches
Operators create and update wafer lots, move them through stages, track wafers and production batches, and view lot-level quality reports.

### Process Execution
Manufacturing processes and process runs are modelled explicitly. Runs capture stage, equipment, operator and measured parameters with lower/upper specification limits and an out-of-spec flag. Runs can be completed and compared.

### Inspection & AI Review
An inspection uploads a wafer image, stores it, calls the AI classifier, persists predicted class, confidence, defect records and a review requirement. Reviewers (quality/process/admin) can mark inspections reviewed with notes and defects. Inspections can be re-analyzed on demand.

### Defect Analytics
Defects store coordinates, size, severity, confidence, status and source. The AI service performs heuristic spatial pattern classification (random, center/edge cluster, streak, directional, ring, localized cluster).

### Yield Prediction
The backend assembles features (defect density, severity index, process out-of-spec rate, equipment risk, inspection coverage, historical yield, etc.) and calls the AI yield model. The result includes predicted yield, confidence interval, uncertainty level and per-factor explanations, and is persisted as a `YieldPrediction`.

### Equipment Health
Equipment telemetry is ingested in batches. The AI service runs robust z-score anomaly detection and logistic risk aggregation, returning risk score/band, failure probability, drivers and a recommended action. Maintenance records track scheduling, downtime and completion.

### Quality Incidents
Incidents capture severity, status lifecycle (open → investigating → containment → resolved → closed), containment and resolution, with optional lot/wafer linkage and assignee.

### Process Recommendations
Recommendations move parameter values toward targets *within* supplied/safety bounds, never auto-apply, and follow a lifecycle: draft → pending approval → approved/rejected → implemented/reverted. Human approval is enforced.

### Dashboard & Analytics
A live summary includes lots in progress, wafers tracked, open inspections, average predicted yield, open incidents, equipment at risk, 7-day defects, pending recommendations, yield trend, equipment health, recent incidents/recommendations and defect/stage distributions.

### Audit Trail
Privileged actions and state transitions are recorded with actor, action, entity, before/after state, IP and user agent.

---

## 7. Technology Stack

| Layer | Technology | Version |
|-------|-----------|---------|
| Frontend language | TypeScript | 5.6 |
| Frontend framework | React | 18.3 |
| Build tool | Vite | 6.0 |
| Routing | React Router | 6.28 |
| Charts | Recharts | 2.15 |
| Backend language | Java | 21 |
| Backend framework | Spring Boot | 3.4.5 |
| Persistence | Spring Data JPA / Hibernate | (managed) |
| Security | Spring Security + JJWT | 0.12.6 |
| Migrations | Flyway | (managed) |
| Database (local) | H2 (file mode) | (managed) |
| Database (docker) | PostgreSQL | (runtime) |
| Cache (optional) | Redis | (managed) |
| AI framework | FastAPI | 0.115 |
| AI server | Uvicorn | 0.34 |
| AI data/imaging | NumPy, Pillow | 2.2 / 11.1 |
| AI validation | Pydantic | 2.10 |

---

## 8. System Architecture

```mermaid
flowchart TB
    subgraph UI["Frontend — React SPA"]
        P["Pages: Dashboard · Lots · Wafers<br/>Inspections · Yield · Equipment<br/>Quality · Recommendations · Admin"]
        AC["API Client (fetch + JWT)"]
        AUTH["Auth Context"]
    end

    subgraph BE["Backend — Spring Boot"]
        SEC["Security Filter Chain<br/>JWT Filter · Rate Limit Filter · CORS"]
        CTL["REST Controllers"]
        SVC["Domain Services"]
        REPO["JPA Repositories"]
        AIC["AI Client (RestClient)"]
        IMG["Image Storage Service"]
        AUD["Audit Service"]
        SCH["Equipment Risk Scheduler"]
    end

    subgraph AI["AI Service — FastAPI"]
        E1["/inspect/classify"]
        E2["/defects/patterns"]
        E3["/yield/predict"]
        E4["/process/anomaly"]
        E5["/equipment/risk"]
        E6["/recommendations/process"]
    end

    subgraph DB["Data"]
        PG[("H2 / PostgreSQL")]
        FS[("Uploads filesystem")]
        RD[("Redis (optional)")]
    end

    P --> AC --> SEC
    SEC --> CTL --> SVC
    SVC --> REPO --> PG
    SVC --> IMG --> FS
    SVC --> AUD --> PG
    SVC --> AIC
    AIC --> E1
    AIC --> E2
    AIC --> E3
    AIC --> E4
    AIC --> E5
    AIC --> E6
    AIC -. metadata cache .-> RD
    SCH --> SVC
```

Detailed component, module-interaction and deployment diagrams: [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md).

---

## 9. Frontend Architecture

- **Entry:** `frontend/src/main.tsx` mounts `<App />` inside a `BrowserRouter` and `AuthProvider`.
- **Routing:** `App.tsx` defines a public `/login` route and a protected layout shell. Routes: `/`, `/lots`, `/lots/:id`, `/wafers/:id`, `/inspections`, `/yield`, `/equipment`, `/quality`, `/recommendations`, `/admin`.
- **Auth:** `auth.tsx` stores the JWT in `localStorage` (`wafermind_token`) and exposes `login`, `logout`, `me`, `user` and `loading`.
- **API client:** `api/client.ts` attaches the bearer token, serializes JSON/FormData, and normalizes errors into `ApiError`.
- **Components:** `Layout.tsx` (role-filtered sidebar, top bar, sign-out) and `ui.tsx` (reusable primitives).
- **Pages:** each domain page (`DashboardPage`, `LotsPage`, `LotDetailPage`, `WaferDetailPage`, `InspectionsPage`, `YieldPage`, `EquipmentPage`, `QualityPage`, `RecommendationsPage`, `AdminPage`, `LoginPage`).
- **Types:** `types/index.ts` mirrors backend DTOs.
- **Styling:** `styles/app.css` (custom design system, no CSS framework).

The dev server proxies `/api` to `http://localhost:18080` by default in `vite.config.ts`; override via `VITE_API_BASE` if needed.

---

## 10. Backend Architecture

The backend follows a layered Spring architecture:

| Package | Responsibility |
|---------|----------------|
| `web` | REST controllers, DTO records, request context, exception handling |
| `service` | Business logic: auth, dashboard, equipment, inspection, process, quality, recommendation, wafer, yield, image storage, audit |
| `domain` | JPA entities and enums |
| `repo` | Spring Data repositories |
| `security` | JWT service/filter, auth principal, rate limiter |
| `ai` | `AiClient` + AI DTOs + unavailable exception |
| `config` | Security, HTTP client, properties, demo data seeder |
| `util` | JSON helpers |

Key cross-cutting behavior:

- **Security chain:** CORS → rate-limit filter → JWT filter → authorization. Only `/api/auth/login`, `/actuator/health` and `/error` are public.
- **Rate limiting:** per-client, per-minute windows stored in memory (240 req/min general, 10 req/min for login).
- **AI resilience:** when the AI service is unreachable, an `AiUnavailableException` is raised and mapped by the global handler; inspections record `AI_UNAVAILABLE`.
- **Auditing:** `AuditService` records actions with before/after snapshots.

---

## 11. Database Architecture

- **Local profile (`application-local.yml`):** H2 file database at `./data/wafermind`, PostgreSQL compatibility mode, `ddl-auto: update`, Flyway disabled.
- **Docker profile (`application-docker.yml`):** PostgreSQL via `DB_URL`, `ddl-auto: none`, Flyway enabled at `classpath:db/migration`.
- **Entities:** `app_user`, `wafer_lot`, `wafer`, `production_batch`, `manufacturing_process`, `process_run`, `process_parameter`, `inspection`, `defect`, `defect_image`, `equipment`, `equipment_telemetry`, `maintenance_record`, `quality_incident`, `process_recommendation`, `yield_prediction`, `audit_log`.

> **Note (known limitation):** The Flyway migration directory (`backend/src/main/resources/db/migration`) currently contains no migration scripts. The Docker/PostgreSQL profile therefore requires migrations to be authored before first production-style startup, or `ddl-auto` must be set explicitly. Local development is unaffected because it uses `ddl-auto: update`. See [`docs/DEPLOYMENT.md`](./docs/DEPLOYMENT.md).

---

## 12. AI/ML Architecture

The AI service (`ai-service/`) is an **independent FastAPI service** that the backend calls over HTTP. It ships as a transparent **demonstration baseline** — no trained weights are loaded and no production metrics are claimed. Every response carries a disclaimer, and the service exposes model cards at `GET /api/v1/models`.

| Model ID | Endpoint | Method | Status |
|----------|----------|--------|--------|
| `wafer-defect-classifier` | `POST /api/v1/inspect/classify` | Handcrafted image-feature heuristic + softmax | DEMO_BASELINE |
| `defect-pattern-analysis` | `POST /api/v1/defects/patterns` | Coordinate-geometry heuristic clustering | DEMO_BASELINE |
| `yield-predictor` | `POST /api/v1/yield/predict` | Transparent weighted-linear model | DEMO_BASELINE |
| `sensor-anomaly` | `POST /api/v1/process/anomaly` | Robust z-score (median/MAD) detector | DEMO_BASELINE |
| `equipment-risk` | `POST /api/v1/equipment/risk` | Logistic risk aggregation | DEMO_BASELINE |
| `process-recommender` | `POST /api/v1/recommendations/process` | Constraint-aware target guidance | DEMO_BASELINE |

**Design guarantees:**

- All outputs are **advisory** (`advisoryOnly=true` where applicable), never auto-applied.
- The classifier reports `uncertain`, `requiresReview` and a `decision` field; low confidence routes to human review.
- `requirements-ml.txt` lists optional heavy libraries (scikit-learn, OpenCV, torch) but the baseline endpoints require only `requirements.txt`.

See [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) and [`docs/DATA_FLOW.md`](./docs/DATA_FLOW.md) for model workflows.

---

## 13. Wafer Inspection Workflow

```mermaid
sequenceDiagram
    participant U as Operator
    participant FE as SPA
    participant BE as Backend
    participant FS as Image Storage
    participant AI as AI Service
    participant DB as Database

    U->>FE: Select wafer + upload image
    FE->>BE: POST /api/inspections (multipart)
    BE->>FS: Persist image (SHA-256 keyed)
    BE->>AI: POST /api/v1/inspect/classify
    AI-->>BE: class, probabilities, confidence, localization, requiresReview
    BE->>DB: Save inspection + defects
    BE-->>FE: InspectionDetail
    alt requiresReview
        U->>FE: Open review, confirm/dismiss defects
        FE->>BE: PATCH /api/inspections/{id}/review
        BE->>DB: Persist review + audit
    end
    BE-->>FE: Updated inspection
```

---

## 14. Defect Detection Workflow

```mermaid
flowchart LR
    IMG["Wafer image"] --> PRE["Grayscale + normalization"]
    PRE --> FEAT["Feature extraction<br/>edge density · elongation<br/>bright/dark blobs · anomaly map"]
    FEAT --> SCORE["Class scores<br/>PARTICLE · SCRATCH · VOID<br/>RESIDUE · NONE"]
    SCORE --> SOFT["Softmax probabilities"]
    SOFT --> DEC["Decision<br/>confidence · margin · requiresReview"]
    DEC --> LOC["8×8 anomaly-grid localization"]
    LOC --> OUT["ClassificationResponse<br/>+ disclaimer"]
```

---

## 15. Image Processing Pipeline

The classifier (`ai-service/app/services/classifier.py`) operates entirely with Pillow + NumPy:

1. **Validation:** verify the image is decodable, reject empty or oversized uploads, and cap total resolution (40 MP).
2. **Grayscale conversion** and scaling to `[0,1]`.
3. **Global statistics:** mean (brightness) and standard deviation (contrast).
4. **Gradient analysis:** `np.gradient` → edge density and a structure tensor whose eigenvalues give elongation.
5. **Blob analysis:** bright/dark mask connected-component counting (down-sampled 4×).
6. **Anomaly map:** absolute difference against a Gaussian-blurred copy; density and 99th-percentile intensity.
7. **Scoring → softmax** over the five classes.
8. **Localization:** top anomaly cells on an 8×8 grid with normalized coordinates and severity.
9. **Quality warnings:** low resolution, low contrast, few edges.

---

## 16. Semiconductor Manufacturing Integration

The domain model reflects real fab concepts — wafer stages (`RAW`, `LITHOGRAPHY`, `ETCH`, `DEPOSITION`, `CMP`, `INSPECTION`, `COMPLETED`), lot/batch genealogy, process parameters with spec limits, equipment classes and telemetry. **There is no live connection to MES/SCADA/PLC systems**; integration is performed through the application's own REST API and telemetry ingestion endpoints. The project demonstrates the data model and workflow, not a certified production integration.

---

## 17. Quality Control Modules

- **Inspections & review** — human disposition of AI results.
- **Defects** — severity, status, source and coordinates.
- **Quality incidents** — lifecycle, containment, resolution and assignment.
- **Lot quality reports** — aggregated lot-level quality view.
- **Audit log** — traceability of privileged actions.

---

## 18. Production Monitoring

- **Dashboard summary** — real-time operational KPIs and distributions.
- **Equipment telemetry** — batch ingestion with anomaly detection.
- **Equipment risk scheduler** — background job (`wafermind.jobs.equipment-risk-enabled`, default every 15 minutes) reassesses equipment risk when enabled.
- **Maintenance tracking** — schedule, start, complete and downtime capture.

---

## 19. Analytics and Reporting

- **Yield analytics** — average predicted yield, prediction count, trend series and latest prediction per lot.
- **Dashboard charts** — yield trend, equipment health, defect distribution and stage distribution (rendered with Recharts).
- **Traceability report** — joined wafer history across batches, runs, inspections, predictions, incidents and audit.

---

## 20. Module Descriptions

| Module | Backend | AI | Frontend |
|--------|---------|----|----------|
| Auth | `AuthController`, `AuthService`, `JwtService` | — | `LoginPage`, `auth.tsx` |
| Admin | `AdminController` | — | `AdminPage` |
| Lots/Wafers | `LotController`, `WaferController` | — | `LotsPage`, `LotDetailPage`, `WaferDetailPage` |
| Batches | `BatchController` | — | within lot views |
| Process | `ProcessController` | recommendations | `RecommendationsPage` |
| Inspection | `InspectionController`, `InspectionService` | classifier, patterns | `InspectionsPage` |
| Yield | `YieldController`, `YieldService` | yield model | `YieldPage` |
| Equipment | `EquipmentController` | anomaly, risk | `EquipmentPage` |
| Quality | `QualityController` | — | `QualityPage` |
| Dashboard | `DashboardController` | — | `DashboardPage` |
| Audit | `AuditController` | — | via admin/quality |

---

## 21. User Roles and Permissions

**Roles:** `ADMIN`, `OPERATOR`, `PROCESS_ENGINEER`, `QUALITY_ENGINEER`, `MAINTENANCE_ENGINEER`.

| Action | ADMIN | OPERATOR | PROCESS_ENGINEER | QUALITY_ENGINEER | MAINTENANCE_ENGINEER |
|--------|:-----:|:--------:|:----------------:|:----------------:|:--------------------:|
| Read domain data | ✅ | ✅ | ✅ | ✅ | ✅ |
| User administration | ✅ | — | — | — | — |
| Lots/batches/process runs | ✅ | ✅ | ✅ | — | — |
| Create inspections | ✅ | ✅ | ✅ | ✅ | — |
| Review/reanalyze inspections | ✅ | — | ✅ | ✅ | — |
| Quality incidents (create/update) | ✅ | create | — | ✅ | — |
| Equipment risk / telemetry | ✅ | — | ✅ | — | ✅ |
| Maintenance records | ✅ | — | — | — | ✅ |
| Recommendation generate/decide | ✅ | — | ✅ | — | — |
| Audit log | ✅ | — | — | ✅ | — |

*Reads of protected resources require authentication; role restrictions above apply to mutations and privileged reads as enforced by `@PreAuthorize`.*

---

## 22. Data Flow

Full data-flow diagrams (context, level-1 DFD, inspection, defect, image, yield, QC) are in [`docs/DATA_FLOW.md`](./docs/DATA_FLOW.md).

High level:

```
User input → SPA → REST API (JWT) → Service layer → Repository → Database
                                     └→ AI Client → FastAPI → response persisted
                                     └→ Image Storage → filesystem
                                     └→ Audit Service → audit_log
```

---

## 23. API Documentation

Backend base path `/api`; AI base path `/api/v1` (separate service). A complete endpoint reference with auth, request/response examples and error codes is in [`docs/API_DOCUMENTATION.md`](./docs/API_DOCUMENTATION.md).

Summary of backend groups: `auth`, `admin/users`, `lots`, `wafers`, `batches`, `processes`, `process-runs`, `inspections`, `yield`, `equipment`, `maintenance`, `incidents`, `recommendations`, `audit`, `dashboard`, `meta`, `ai`.

---

## 24. Database Design

The entity relationship diagram, indexes and constraints are documented in [`docs/SYSTEM_DESIGN.md`](./docs/SYSTEM_DESIGN.md#entity-relationship-diagram). Core relationships:

- `WaferLot` 1—* `Wafer`, `ProductionBatch`, `ProcessRun`, `YieldPrediction`, `QualityIncident`
- `Wafer` 1—* `Inspection`, `Defect`, `ProcessRun`, `YieldPrediction`
- `Inspection` 1—* `Defect`, 1—1 `DefectImage`
- `Equipment` 1—* `EquipmentTelemetry`, `MaintenanceRecord`, `ProcessRun`, `Inspection`
- `ProcessRun` 1—* `ProcessParameter`, `ProcessRecommendation`
- `AppUser` referenced by created/reviewed/assigned/operator fields
- `AuditLog` standalone, indexed by time/entity/actor

---

## 25. Installation Prerequisites

| Tool | Version |
|------|---------|
| Java JDK | 21+ |
| Maven | 3.9+ |
| Node.js + npm | 18+ (Node 20+ recommended) |
| Python | 3.12+ |
| Docker (optional) | For containerized deployment |

---

## 26. Environment Configuration

Copy the example file and adjust values:

```bash
cp .env.example .env
```

| Variable | Default | Purpose |
|----------|---------|---------|
| `POSTGRES_DB` | `wafermind` | Postgres database name (docker) |
| `POSTGRES_USER` | `wafermind` | Postgres user (docker) |
| `POSTGRES_PASSWORD` | `change-me-local-postgres` | Postgres password (docker) |
| `WAFERMIND_JWT_SECRET` | dev placeholder | JWT signing secret — **must be ≥ 32 bytes**, use a strong random value |
| `WAFERMIND_ADMIN_PASSWORD` | `ChangeMe!123` | Seeded admin/demo password |
| `WAFERMIND_DEMO_DATA` | `true` | Seed synthetic demo dataset |
| `WAFERMIND_AI_BASE_URL` | `http://localhost:8000` (`http://ai-service:8000` in docker) | AI service URL |
| `WAFERMIND_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:8080` | Allowed CORS origins |
| `WAFERMIND_AI_ENABLED` | `true` | Toggle AI integration |
| `WAFERMIND_STORAGE_DIR` | `./data/uploads` | Image storage directory |
| `WAFERMIND_JOBS_ENABLED` | `true` | Enable background risk job |
| `SERVER_PORT` | `8080` | Backend HTTP port |
| `VITE_API_BASE` | empty | Optional frontend API base override |

> Never commit a real `.env`. Only `.env.example` is tracked.

---

## 27. Step-by-Step Installation

### 27.1 AI service

```bash
cd ai-service
python -m venv .venv
# Windows
.venv\Scripts\activate
# macOS/Linux
source .venv/bin/activate
pip install -r requirements.txt
# optional heavy ML extras (not required by the baseline endpoints)
# pip install -r requirements-ml.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Verify: `GET http://localhost:8000/health`.

### 27.2 Backend

```bash
cd backend
mvn spring-boot:run
# or build a runnable jar
mvn clean package
java -jar target/wafermind-backend-1.0.0.jar
```

The default profile is `local` (H2 file DB + demo data). Verify: `GET http://localhost:8080/actuator/health`.

### 27.3 Frontend

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` and sign in with `admin` / `ChangeMe!123` (or your configured password).

---

## 28. Running the Application

Start all three services (AI → backend → frontend). Recommended order: AI service first so the backend's AI health checks succeed.

| Service | Command | URL |
|---------|---------|-----|
| AI | `uvicorn app.main:app --port 8000` | `http://localhost:8000` |
| Backend | `mvn spring-boot:run` | `http://localhost:8080` |
| Frontend | `npm run dev` | `http://localhost:5173` |

---

## 29. Testing Instructions

### AI service (pytest)

```bash
cd ai-service
.venv\Scripts\activate        # Windows
pytest -q
```

Tests live in `ai-service/tests/test_api.py` and exercise health, model cards, classification (with synthetic wafer images), patterns, yield, anomaly, risk and recommendations.

### Backend

```bash
cd backend
mvn test
```

The backend is validated for compilation and packaging. (Test sources are currently minimal; see the changelog and future enhancements.)

### Frontend build

```bash
cd frontend
npm run build      # tsc -b && vite build
npm run preview
```

---

## 30. Deployment Instructions

- **AI service** — `ai-service/Dockerfile` builds a hardened Python 3.12-slim image running Uvicorn with a `/health` healthcheck.
- **Backend** — package a fat jar (`mvn clean package`) and run with the `docker` profile, supplying `DB_URL`, `DB_USER`, `DB_PASSWORD`, `REDIS_HOST`/`REDIS_PORT`, `WAFERMIND_JWT_SECRET` and `WAFERMIND_AI_BASE_URL`.
- **Frontend** — `npm run build` produces a static bundle in `frontend/dist`, servable by any static host or reverse proxy that forwards `/api` to the backend.
- **Database** — PostgreSQL with Flyway enabled. Provide migrations before first start (see the note in [§11](#11-database-architecture)).

Full guidance, including reverse-proxy and production hardening notes: [`docs/DEPLOYMENT.md`](./docs/DEPLOYMENT.md).

---

## 31. Security Considerations

- **JWT**: HMAC-SHA signing; secret validated to be ≥ 32 bytes; 8-hour default expiry.
- **RBAC**: method-level `@PreAuthorize` on mutations and privileged reads.
- **Rate limiting**: in-memory per-client windows; login endpoint stricter.
- **CORS**: explicit allowed origins, credentials disabled.
- **Headers**: frame options denied; stateless sessions; CSRF disabled (token-based API).
- **Image handling**: size, type and resolution checks; content-type sniffing avoided; filenames sanitized on serving.
- **Secrets**: only `.env.example` is tracked. Rotate the demo admin password and JWT secret for any shared deployment.
- **AI**: advisory-only with explicit disclaimers; no model auto-applies changes.

See [`SECURITY.md`](./SECURITY.md) for the disclosure policy.

---

## 32. Error Handling

- **Backend** — `ApiExceptionHandler` maps validation errors, authentication/authorization failures, not-found, conflict and unexpected errors into consistent JSON (`error`, `message`). AI failures produce `AiUnavailableException` and are surfaced without leaking internals.
- **AI service** — global exception handler returns `{ "detail", "status": "error" }` with `500`; input validation returns `400/413/415/422` with actionable messages.
- **Frontend** — `ApiError` normalizes non-2xx responses; pages render error banners and empty states.

---

## 33. Troubleshooting

| Symptom | Likely cause | Fix |
|---------|--------------|-----|
| Login fails with seeded credentials | Demo seeding disabled or custom admin password | Set `WAFERMIND_DEMO_DATA=true` and matching `WAFERMIND_ADMIN_PASSWORD` |
| AI endpoints return unavailable | AI service not running or wrong URL | Start AI service; check `WAFERMIND_AI_BASE_URL` |
| `WAFERMIND_JWT_SECRET must be at least 32 bytes` | Short secret | Provide a ≥ 32-byte random secret |
| Frontend can't reach API in dev | Proxy target mismatch | Align `vite.config.ts` proxy with backend port or set `VITE_API_BASE` |
| CORS errors | Origin not allow-listed | Add origin to `WAFERMIND_ALLOWED_ORIGINS` |
| Postgres tables missing in docker | Empty Flyway migration dir | Add baseline migrations or set `ddl-auto` |
| Images not served | Storage path missing / permissions | Verify `WAFERMIND_STORAGE_DIR` and filesystem access |

---

## 34. Future Enhancements

- Author Flyway baseline migrations and CI migration checks.
- Replace heuristic AI baselines with trained, validated models (and publish real metrics).
- Add backend integration test coverage (auth, inspection, yield, RBAC).
- Add WebSocket/live telemetry streaming.
- Add pagination/filtering polish and export (CSV/PDF) for reports.
- Add container orchestration manifests (backend/frontend Dockerfiles, compose).
- Add structured tracing/metrics dashboards.

---

## 35. Contribution Guidelines

See [`CONTRIBUTING.md`](./CONTRIBUTING.md) and [`CODE_OF_CONDUCT.md`](./CODE_OF_CONDUCT.md). In short: fork, branch from `main`, keep changes focused, add tests, run builds, and open a pull request with a clear description.

---

## 36. Author

**N J Bala Manikantan** — [@Njbalamani](https://github.com/Njbalamani)

---

## 37. License

MIT License — [`LICENSE`](./LICENSE). Copyright (c) 2026 N J Bala Manikantan.
