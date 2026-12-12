# Architecture

> All diagrams are authored in [Mermaid](https://mermaid.js.org/) and render natively on GitHub. They describe the **actual implemented** system only.

## 1. Architectural Style

WaferMind-AI is a **three-tier, service-oriented web application**:

1. **Presentation tier** — a React single-page application.
2. **Application/logic tier** — a Spring Boot backend that owns the domain model and orchestrates inference.
3. **Inference tier** — an independent FastAPI service for advisory AI.
4. **Data tier** — a relational database (H2 locally, PostgreSQL in container/production), a filesystem for uploaded images, and an optional Redis cache for AI model metadata.

The backend is the **system of record**. The browser never communicates with the AI service or the database directly.

## 2. System Architecture

```mermaid
flowchart TB
    subgraph Browser["Presentation Tier"]
        direction TB
        SPA["React SPA<br/>(TypeScript + Vite)"]
        TOKEN[("localStorage JWT")]
        SPA --- TOKEN
    end

    subgraph App["Application Tier — Spring Boot"]
        direction TB
        FILTERS["Security Filters<br/>CORS · Rate Limit · JWT"]
        REST["REST Controllers<br/>/api/**"]
        SERVICES["Domain Services"]
        REPOS["JPA Repositories"]
        AICLIENT["AI Client"]
        AUDIT["Audit Service"]
        IMAGESVC["Image Storage Service"]
        FILTERS --> REST --> SERVICES
        SERVICES --> REPOS
        SERVICES --> AICLIENT
        SERVICES --> AUDIT
        SERVICES --> IMAGESVC
    end

    subgraph AI["Inference Tier — FastAPI"]
        direction TB
        CLS["Classifier"]
        PAT["Patterns"]
        YLD["Yield"]
        ANO["Anomaly"]
        RSK["Risk"]
        REC["Recommender"]
    end

    subgraph Data["Data Tier"]
        DB[("H2 / PostgreSQL")]
        FILES[("Uploads filesystem")]
        REDIS[("Redis<br/>optional")]
    end

    SPA -->|"HTTPS · Bearer JWT"| FILTERS
    REPOS --> DB
    AUDIT --> DB
    IMAGESVC --> FILES
    AICLIENT -->|"HTTP + JSON / multipart"| CLS
    AICLIENT --> PAT
    AICLIENT --> YLD
    AICLIENT --> ANO
    AICLIENT --> RSK
    AICLIENT --> REC
    AICLIENT -.->|"model metadata (60s TTL)"| REDIS
```

## 3. Component Diagram

```mermaid
flowchart LR
    subgraph Frontend["frontend/"]
        MAIN["main.tsx"]
        APP["App.tsx (routes)"]
        AUTH["auth.tsx"]
        APIC["api/client.ts"]
        PAGES["pages/*"]
        LAYOUT["components/Layout.tsx"]
        MAIN --> APP --> LAYOUT --> PAGES
        APP --> AUTH
        PAGES --> APIC
        APIC --> AUTH
    end

    subgraph Backend["backend/"]
        W["web/ (controllers, DTOs)"]
        S["service/"]
        R["repo/"]
        D["domain/"]
        SEC["security/"]
        AIPKG["ai/"]
        CFG["config/"]
        W --> S
        S --> R
        S --> AIPKG
        S --> SEC
        R --> D
        CFG --> SEC
    end

    subgraph AIService["ai-service/app/"]
        M["main.py (FastAPI app)"]
        SCH["schemas.py"]
        SVC["services/*"]
        M --> SCH
        M --> SVC
    end

    APIC -->|"/api"| W
    AIPKG -->|"/api/v1"| M
```

## 4. Module Interaction

```mermaid
sequenceDiagram
    participant FE as Frontend
    participant SEC as Security Filters
    participant CTL as Controller
    participant SVC as Service
    participant REPO as Repository
    participant AI as AI Service
    participant DB as Database

    FE->>SEC: Request + Bearer JWT
    SEC->>SEC: Rate limit + JWT validate
    SEC->>CTL: Authorized request
    CTL->>SVC: Business operation
    SVC->>REPO: Load/persist entities
    REPO->>DB: SQL
    opt AI-assisted operation
        SVC->>AI: Inference request
        AI-->>SVC: Advisory result + disclaimer
        SVC->>REPO: Persist AI result
    end
    SVC-->>CTL: DTO
    CTL-->>FE: JSON response
```

## 5. Frontend Architecture

```mermaid
flowchart TB
    Router["React Router"] --> Public["/login"]
    Router --> Guard["Protected Layout"]
    Guard --> Dash["/ Dashboard"]
    Guard --> Lots["/lots, /lots/:id"]
    Guard --> Wafers["/wafers/:id"]
    Guard --> Insp["/inspections"]
    Guard --> Yield["/yield"]
    Guard --> Equip["/equipment"]
    Guard --> Qual["/quality"]
    Guard --> Reco["/recommendations"]
    Guard --> Admin["/admin (ADMIN only)"]
    Dash & Lots & Wafers & Insp & Yield & Equip & Qual & Reco & Admin --> Client["api/client.ts → /api"]
```

- The layout filters navigation by the authenticated user's role.
- All requests are proxied to the backend under `/api`.

## 6. Backend Layering

| Layer | Example | Responsibility |
|-------|---------|----------------|
| Filter | `JwtAuthenticationFilter`, `RateLimitFilter` | Cross-cutting request security |
| Web | `InspectionController`, `Dtos` | HTTP boundary, validation, mapping |
| Service | `InspectionService`, `YieldService` | Transactions and business rules |
| Repository | `InspectionRepository`, `DefectRepository` | Persistence |
| Domain | `Inspection`, `Defect` | Entity model and enums |
| Integration | `AiClient` | AI contract and fault isolation |
| Platform | `SecurityConfig`, `WaferMindProperties` | Configuration |

## 7. AI Service Architecture

```mermaid
flowchart LR
    REQ["HTTP request"] --> MW["Request timer middleware"]
    MW --> ROUTE["Route handler"]
    ROUTE --> VALID["Pydantic validation"]
    VALID --> SVC["Deterministic heuristic service"]
    SVC --> RESP["Typed response + disclaimer"]
    ROUTE -. validation error .-> ERR["HTTP 4xx JSON"]
    SVC -. unhandled error .-> EH["Global handler → 500 JSON"]
```

Each model exposes a model card via `GET /api/v1/models` describing type, status, training provenance and limitations.

## 8. Deployment Architecture

```mermaid
flowchart TB
    USER["User browser"] --> PROXY["Reverse proxy / TLS termination<br/>(recommended)"]
    PROXY -->|"static bundle"| FEDIST["frontend/dist"]
    PROXY -->|"/api"| BE["backend jar<br/>profile=docker"]

    subgraph Backend["backend jar (Spring Boot)"]
        BE
    end

    BE -->|"JDBC"| PG[("PostgreSQL")]
    BE -->|"optional cache"| REDIS[("Redis")]
    BE -->|"HTTP"| AI["ai-service container<br/>Uvicorn :8000"]
    BE -->|"files"| VOL[("uploads volume")]
    AI --> AIVOL[("model assets volume (empty baseline)")]
```

Notes:

- The AI service has a production-style `Dockerfile` with a non-root user and healthcheck.
- The backend is packaged as a fat jar.
- The frontend is a static build.
- PostgreSQL schema management via Flyway requires authored migrations (see [DEPLOYMENT.md](DEPLOYMENT.md)).

## 9. Technology Decisions

| Decision | Rationale | Trade-off |
|----------|-----------|-----------|
| Separate AI service | Independent scaling, language fit for data/imaging | Extra hop and operational surface |
| Advisory-only AI | Safety and honesty; human accountability | Not fully automated |
| Mockable AI DTOs | Backend resilient to AI outages | Requires contract maintenance |
| H2 local / Postgres prod | Zero-setup local dev, real DB in prod | Profile differences |
| In-memory rate limiting | Simple, dependency-free | Not distributed across replicas |
| Seeded demo data | Instant explorability | Must be disabled for production |
