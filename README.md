<div align="center">

# WAFER-MIND-AI

### Semiconductor Manufacturing Intelligence, Wafer Traceability & Yield Analytics

*An end-to-end, human-in-the-loop platform for wafer inspection, defect review, equipment health and yield forecasting.*

[![License: MIT](https://img.shields.io/badge/License-MIT-22c55e.svg)](./LICENSE)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-6DB33F.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-61DAFB.svg)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.6-3178C6.svg)](https://www.typescriptlang.org/)
[![FastAPI](https://img.shields.io/badge/FastAPI-0.115-009688.svg)](https://fastapi.tiangolo.com/)
[![Python](https://img.shields.io/badge/Python-3.12-3776AB.svg)](https://www.python.org/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-ready-4169E1.svg)](https://www.postgresql.org/)

[Overview](#overview) · [Features](#core-features) · [Architecture](#system-overview) · [Screenshots](#application-screenshots) · [Documentation](#documentation) · [Installation](#installation-overview)

</div>

---

## Overview

**WAFER-MIND-AI** is a full-stack manufacturing-intelligence application for semiconductor fabrication. It models the real operational chain from **wafer lot → wafer → process run → inspection → defect → yield prediction → quality incident**, and layers advisory AI/ML services on top of that chain.

The platform is built around three principles:

1. **Traceability first** — every wafer, process run, inspection, defect and decision is linked and auditable.
2. **Human-in-the-loop by design** — AI outputs are *advisory*. High-uncertainty results are routed to human review, and process recommendations always require authorized approval before any change is applied.
3. **Honest engineering** — the ML service ships as a transparent, deterministic **demonstration baseline**. It does not claim production-validated accuracy and never fabricates performance metrics.

> **Status:** Educational / portfolio engineering project. The AI layer is a transparent heuristic baseline, not a trained or production-validated semiconductor model. See [`SECURITY.md`](./Wafer-Mind-AI/SECURITY.md) and the model cards exposed by the AI service.

---

## Problem Statement

Semiconductor fabs generate enormous volumes of heterogeneous data — lot genealogy, process parameters, tool telemetry, inspection images, defect maps and yield history. In practice this data is fragmented across disconnected tools and spreadsheets, which leads to:

- **Weak traceability** — hard to reconstruct exactly what happened to a wafer.
- **Delayed quality response** — defects and excursions are found late.
- **Opaque decision-making** — yield and equipment decisions are not explainable or auditable.
- **Unsafe automation** — AI suggestions are either ignored or applied without guardrails.

WAFER-MIND-AI addresses these gaps by unifying the operational data model in one application and wrapping AI-assisted decisions in reviewable, auditable workflows.

---

## Project Objectives

| # | Objective | How it is addressed |
|---|-----------|---------------------|
| 1 | Unify fab operational data | Relational domain model spanning lots, wafers, batches, process runs, inspections, defects, equipment, incidents, recommendations and yield |
| 2 | Enable end-to-end traceability | Dedicated traceability API joining wafer → lot → batches → runs → inspections → predictions → incidents → audit trail |
| 3 | Support reviewable AI inspection | Image classification with confidence / uncertainty, review status and human disposition |
| 4 | Provide explainable yield estimates | Factor-by-factor contribution breakdown with confidence bounds |
| 5 | Monitor equipment health | Telemetry ingestion, statistical anomaly detection and risk scoring |
| 6 | Guardrail process optimization | Bounded, constraint-aware, approval-gated parameter recommendations |
| 7 | Enforce security and auditability | JWT auth, role-based access control, rate limiting, versioned records and audit log |

---

## Proposed Solution

WAFER-MIND-AI is composed of three cooperating services behind a single, responsive web console:

- **A React + TypeScript single-page frontend** — the operator/engineer console (dashboard, lots & wafers, inspections, yield, equipment, quality, recommendations, admin).
- **A Spring Boot Java backend** — the system of record: domain model, REST API, authentication/authorization, audit logging, image storage, and orchestration of AI calls.
- **A FastAPI Python AI service** — independent inference service exposing classification, defect-pattern analysis, yield prediction, sensor anomaly detection, equipment risk and process recommendation endpoints.

---

## Core Features

| Domain | Capability | Implemented In |
|--------|-----------|----------------|
| **Authentication** | JWT login, role-based access control, per-client rate limiting | Backend |
| **User administration** | Create / update users and roles, enable/disable accounts | Backend + Admin UI |
| **Traceability** | Lot & wafer registry, batch tracking, process runs and parameter capture | Backend + UI |
| **Inspection & AI review** | Image upload, AI classification, localization, review workflow | Backend + AI + UI |
| **Defect analytics** | Defect records, severity, spatial pattern analysis | Backend + AI |
| **Yield prediction** | Advisory yield forecast with confidence interval and factor explanations | Backend + AI + UI |
| **Equipment health** | Telemetry, robust z-score anomaly detection, risk scoring, maintenance | Backend + AI + UI |
| **Quality management** | Incidents with severity, containment, resolution and lifecycle | Backend + UI |
| **Process recommendations** | Constraint-bounded suggestions with mandatory human approval | Backend + AI + UI |
| **Analytics** | Live dashboard, yield trends, defect and stage distributions | Backend + UI |
| **Governance** | Audit log of privileged actions and state transitions | Backend |

---

## Technology Stack

| Layer | Technologies |
|-------|--------------|
| **Frontend** | React 18, TypeScript 5.6, Vite 6, React Router 6, Recharts, custom CSS |
| **Backend** | Java 21, Spring Boot 3.4.5, Spring Security, Spring Data JPA, JWT (JJWT 0.12), Flyway, Spring Actuator |
| **AI Service** | Python 3.12, FastAPI 0.115, Uvicorn, Pydantic 2, NumPy, Pillow |
| **Databases** | H2 (file mode, local development), PostgreSQL (Docker / production profile) |
| **Caching** | Redis (optional — used only to cache AI model metadata) |
| **Tooling** | Maven 3.9, npm, Docker (AI container image), pytest |

---

## System Overview

```mermaid
flowchart LR
    subgraph Client["Browser"]
        UI["React SPA<br/>Vite + TypeScript"]
    end

    subgraph Backend["Spring Boot Backend :8080"]
        API["REST API<br/>JWT + RBAC + Rate Limit"]
        DOMAIN["Domain & Services<br/>Traceability · Inspection · Yield<br/>Equipment · Quality · Recommendations"]
        AUDIT["Audit Log"]
        STORE["Image Storage<br/>./data/uploads"]
    end

    subgraph AISVC["FastAPI AI Service :8000"]
        CLS["Defect Classifier"]
        PAT["Pattern Analysis"]
        YLD["Yield Predictor"]
        ANO["Sensor Anomaly"]
        RSK["Equipment Risk"]
        RECO["Process Recommender"]
    end

    subgraph Data["Data Layer"]
        DB[("H2 / PostgreSQL")]
        REDIS[("Redis<br/>optional")]
    end

    UI -->|HTTPS / JSON| API
    API --> DOMAIN
    DOMAIN --> DB
    DOMAIN --> STORE
    DOMAIN --> AUDIT
    AUDIT --> DB
    DOMAIN -->|HTTP| CLS
    DOMAIN -->|HTTP| PAT
    DOMAIN -->|HTTP| YLD
    DOMAIN -->|HTTP| ANO
    DOMAIN -->|HTTP| RSK
    DOMAIN -->|HTTP| RECO
    DOMAIN -.->|model metadata cache| REDIS
```

The backend is the **system of record** and the only component that talks to both the database and the AI service. The frontend never calls the AI service directly. See [`docs/ARCHITECTURE.md`](./Wafer-Mind-AI/docs/ARCHITECTURE.md) for the complete component, deployment and module-interaction diagrams.

---

## Application Screenshots

> Screenshots are captured from the running application using the seeded demo dataset.

| Login | Dashboard |
|-------|-----------|
| ![Login](./Wafer-Mind-AI/docs/images/login.png) | ![Dashboard](./Wafer-Mind-AI/docs/images/dashboard.png) |

| Lots & Wafers | Inspections |
|---------------|-------------|
| ![Lots](./Wafer-Mind-AI/docs/images/lots.png) | ![Inspections](./Wafer-Mind-AI/docs/images/inspections.png) |

| Yield Analytics | Equipment Health |
|-----------------|------------------|
| ![Yield](./Wafer-Mind-AI/docs/images/yield.png) | ![Equipment](./Wafer-Mind-AI/docs/images/equipment.png) |

| Quality Incidents | Process Recommendations |
|-------------------|--------------------------|
| ![Quality](./Wafer-Mind-AI/docs/images/quality.png) | ![Recommendations](./Wafer-Mind-AI/docs/images/recommendations.png) |

---

## Key Capabilities

- **Traceability graph** — reconstruct the full lifecycle of any wafer with a single request.
- **Reviewable AI inspection** — confidence, probabilities, localization and explicit `requiresReview` routing.
- **Explainable yield** — transparent weighted factors plus lower/upper bounds and uncertainty level.
- **Equipment risk** — robust z-score anomaly detection and logistic risk aggregation with human-readable drivers.
- **Approval-gated optimization** — recommendations are clamped to safety bounds and never auto-applied.
- **Governance** — every privileged mutation is written to an immutable-styled audit trail.

---

## Installation Overview

```bash
# 1. Start the AI service (Python 3.12)
cd Wafer-Mind-AI/ai-service
python -m venv .venv
. .venv/Scripts/activate        # Windows
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000

# 2. Start the backend (Java 21, local H2 profile)
cd ../backend
mvn spring-boot:run             # serves http://localhost:8080

# 3. Start the frontend (Node 18+)
cd ../frontend
npm install
npm run dev                     # serves http://localhost:5173
```

Default local demo login: **`admin` / `ChangeMe!123`** (configurable via `WAFERMIND_ADMIN_PASSWORD`). Full instructions, environment variables and production notes are in [`docs/INSTALLATION.md`](./Wafer-Mind-AI/docs/INSTALLATION.md).

---

## Documentation

| Document | Description |
|----------|-------------|
| [Project README](./Wafer-Mind-AI/README.md) | Complete technical engineering documentation |
| [Architecture](./Wafer-Mind-AI/docs/ARCHITECTURE.md) | System, component, module and deployment diagrams |
| [System Design](./Wafer-Mind-AI/docs/SYSTEM_DESIGN.md) | Use cases, sequence diagrams, ERD, data model, security |
| [Data Flow](./Wafer-Mind-AI/docs/DATA_FLOW.md) | DFDs, inspection, defect, image, yield and QC workflows |
| [Installation](./Wafer-Mind-AI/docs/INSTALLATION.md) | Prerequisites, environment, step-by-step setup |
| [API Documentation](./Wafer-Mind-AI/docs/API_DOCUMENTATION.md) | REST endpoints, AI endpoints, auth and examples |
| [Deployment](./Wafer-Mind-AI/docs/DEPLOYMENT.md) | Local, Docker, PostgreSQL and production guidance |
| [Contributing](./Wafer-Mind-AI/CONTRIBUTING.md) | Contribution workflow and standards |
| [Security](./Wafer-Mind-AI/SECURITY.md) | Security model and responsible disclosure |
| [Changelog](./Wafer-Mind-AI/CHANGELOG.md) | Release history |

---

## Project Highlights

- **Three-tier, polyglot architecture** — React/TypeScript, Spring Boot/Java and FastAPI/Python working as one product.
- **Domain-accurate modelling** — the schema mirrors real fab concepts rather than a generic CRUD demo.
- **Ethical AI presentation** — explicit disclaimers, model cards and human-review routing instead of inflated claims.
- **Security-conscious backend** — stateless JWT, role checks on mutations, per-client rate limiting and audit logging.
- **Reproducible demo data** — a seeded dataset makes the whole application explorable immediately.

---

## Author

**N J Bala Manikantan**

- GitHub: [@Njbalamani](https://github.com/Njbalamani)

---

## License

This project is licensed under the **MIT License**. See [`LICENSE`](./LICENSE) and [`Wafer-Mind-AI/LICENSE`](./Wafer-Mind-AI/LICENSE).

```
Copyright (c) 2026 N J Bala Manikantan
```
