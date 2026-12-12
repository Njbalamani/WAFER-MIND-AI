# System Design

This document describes use cases, runtime sequences, the data model and security design of WaferMind-AI. Diagrams are Mermaid and render on GitHub.

## 1. Actors and Use Cases

```mermaid
flowchart LR
    Admin(["Administrator"])
    Operator(["Operator"])
    Process(["Process Engineer"])
    Quality(["Quality Engineer"])
    Maint(["Maintenance Engineer"])

    UC1(["Sign in / out"])
    UC2(["Manage users & roles"])
    UC3(["Manage lots, wafers & batches"])
    UC4(["Record process runs & parameters"])
    UC5(["Upload & review inspections"])
    UC6(["Predict yield"])
    UC7(["Monitor equipment & risk"])
    UC8(["Manage quality incidents"])
    UC9(["Review process recommendations"])
    UC10(["View dashboard & audit"])

    Admin --> UC1 & UC2 & UC10
    Operator --> UC1 & UC3 & UC4 & UC5
    Process --> UC1 & UC4 & UC5 & UC6 & UC9
    Quality --> UC1 & UC5 & UC8 & UC10
    Maint --> UC1 & UC7
```

## 2. Sequence Diagrams

### 2.1 Authentication

```mermaid
sequenceDiagram
    participant U as User
    participant FE as SPA
    participant BE as AuthController
    participant SVC as AuthService
    participant JWT as JwtService
    participant DB as Database

    U->>FE: username + password
    FE->>BE: POST /api/auth/login
    BE->>SVC: login()
    SVC->>DB: findByUsername
    SVC->>SVC: BCrypt verify + audit
    SVC->>JWT: issue(user)
    JWT-->>SVC: signed token
    SVC-->>BE: LoginResponse(token, user)
    BE-->>FE: 200 + token
    FE->>FE: store token in localStorage
    FE->>BE: GET /api/auth/me (Bearer)
    BE-->>FE: current user
```

### 2.2 Create Inspection (AI-assisted)

```mermaid
sequenceDiagram
    participant U as Operator
    participant FE as SPA
    participant BE as InspectionService
    participant ST as ImageStorageService
    participant AI as AI Service
    participant DB as Database

    U->>FE: select wafer + image
    FE->>BE: POST /api/inspections (multipart)
    BE->>ST: store image (UUID + sha256)
    BE->>AI: classify(image)
    alt AI available
        AI-->>BE: class, confidence, localization, requiresReview
        BE->>DB: save inspection (AI_COMPLETE / NEEDS_REVIEW) + defects
    else AI unavailable
        BE->>DB: save inspection (AI_UNAVAILABLE)
    end
    BE-->>FE: InspectionDetail
```

### 2.3 Yield Prediction

```mermaid
sequenceDiagram
    participant FE as SPA
    participant YC as YieldController
    participant YS as YieldService
    participant DB as Database
    participant AI as AI Service

    FE->>YC: POST /api/yield/predict {lotId/batchId/waferId}
    YC->>YS: predict()
    YS->>DB: aggregate defects, severity, OOS, equipment risk, coverage
    YS->>AI: POST /api/v1/yield/predict {features}
    AI-->>YS: predicted, bounds, confidence, factors
    YS->>DB: persist YieldPrediction
    YS-->>FE: YieldPredictionView
```

### 2.4 Equipment Risk

```mermaid
sequenceDiagram
    participant FE as SPA
    participant EC as EquipmentController
    participant ES as EquipmentService
    participant AI as AI Service
    participant DB as Database

    FE->>EC: POST /api/equipment/{id}/assess-risk
    EC->>ES: assessRisk()
    ES->>DB: load telemetry window + health + utilization
    ES->>AI: POST /api/v1/equipment/risk
    AI-->>ES: riskScore, band, drivers, action
    ES->>DB: update equipment.riskScore/riskAssessedAt
    ES-->>FE: EquipmentRiskView
```

### 2.5 Recommendation Approval

```mermaid
sequenceDiagram
    participant PE as Process Engineer
    participant FE as SPA
    participant RC as RecommendationController
    participant AI as AI Service
    participant DB as Database

    PE->>FE: generate for process run
    FE->>RC: POST /api/recommendations/generate
    RC->>AI: POST /api/v1/recommendations/process
    AI-->>RC: bounded suggestions (approval required)
    RC->>DB: save recommendation (DRAFT)
    PE->>FE: submit for approval
    FE->>RC: POST /api/recommendations/{id}/submit
    RC->>DB: status → PENDING_APPROVAL
    PE->>FE: decision
    FE->>RC: POST /api/recommendations/{id}/decision
    RC->>DB: APPROVED / REJECTED + audit
```

## 3. Entity Relationship Diagram

```mermaid
erDiagram
    APP_USER ||--o{ INSPECTION : "created_by / reviewed_by"
    APP_USER ||--o{ PROCESS_RUN : operator
    APP_USER ||--o{ MAINTENANCE_RECORD : performed_by
    APP_USER ||--o{ QUALITY_INCIDENT : assigned_to
    APP_USER ||--o{ PROCESS_RECOMMENDATION : "created_by / reviewed_by"
    APP_USER ||--o{ YIELD_PREDICTION : created_by

    WAFER_LOT ||--o{ WAFER : contains
    WAFER_LOT ||--o{ PRODUCTION_BATCH : scheduled_as
    WAFER_LOT ||--o{ PROCESS_RUN : executes
    WAFER_LOT ||--o{ YIELD_PREDICTION : forecasts
    WAFER_LOT ||--o{ QUALITY_INCIDENT : concerns

    WAFER ||--o{ INSPECTION : inspected_by
    WAFER ||--o{ DEFECT : exhibits
    WAFER ||--o{ PROCESS_RUN : processed_in
    WAFER ||--o{ YIELD_PREDICTION : estimates

    PRODUCTION_BATCH ||--o{ PROCESS_RUN : groups
    PRODUCTION_BATCH ||--o{ YIELD_PREDICTION : estimates

    MANUFACTURING_PROCESS ||--o{ PROCESS_RUN : instantiates
    PROCESS_RUN ||--o{ PROCESS_PARAMETER : records
    PROCESS_RUN ||--o{ PROCESS_RECOMMENDATION : yields

    EQUIPMENT ||--o{ EQUIPMENT_TELEMETRY : emits
    EQUIPMENT ||--o{ MAINTENANCE_RECORD : serviced_by
    EQUIPMENT ||--o{ PROCESS_RUN : used_in
    EQUIPMENT ||--o{ INSPECTION : used_in

    INSPECTION ||--o{ DEFECT : detects
    INSPECTION ||--o{ DEFECT_IMAGE : stores

    APP_USER {
        uuid id PK
        string username UK
        string password_hash
        string role
        boolean enabled
    }
    WAFER_LOT {
        uuid id PK
        string lot_code UK
        string product_code
        int quantity
        string status
        string current_stage
    }
    WAFER {
        uuid id PK
        string wafer_code UK
        uuid wafer_lot_id FK
        int slot_number
        string status
        string current_stage
    }
    PRODUCTION_BATCH {
        uuid id PK
        string batch_code UK
        uuid wafer_lot_id FK
        string line
        string status
    }
    PROCESS_RUN {
        uuid id PK
        string run_code UK
        uuid manufacturing_process_id FK
        uuid wafer_lot_id FK
        uuid production_batch_id FK
        uuid wafer_id FK
        uuid equipment_id FK
        uuid operator_id FK
        string status
        string stage
    }
    PROCESS_PARAMETER {
        uuid id PK
        uuid process_run_id FK
        string parameter_name
        double measurement_value
        boolean within_spec
    }
    INSPECTION {
        uuid id PK
        string inspection_code UK
        uuid wafer_id FK
        uuid equipment_id FK
        string status
        string predicted_class
        double ai_confidence
        boolean requires_review
    }
    DEFECT {
        uuid id PK
        uuid inspection_id FK
        uuid wafer_id FK
        string defect_type
        double coordinate_x
        double coordinate_y
        string severity
        string status
    }
    DEFECT_IMAGE {
        uuid id PK
        uuid inspection_id FK
        string storage_key UK
        string sha256
    }
    EQUIPMENT {
        uuid id PK
        string equipment_code UK
        string equipment_type
        string status
        double utilization_percent
        double health_score
        double risk_score
    }
    EQUIPMENT_TELEMETRY {
        uuid id PK
        uuid equipment_id FK
        string sensor_name
        double metric_value
        string unit
    }
    MAINTENANCE_RECORD {
        uuid id PK
        uuid equipment_id FK
        string record_type
        string status
        int downtime_minutes
    }
    QUALITY_INCIDENT {
        uuid id PK
        string incident_code UK
        string title
        string severity
        string status
        uuid wafer_lot_id FK
        uuid wafer_id FK
    }
    PROCESS_RECOMMENDATION {
        uuid id PK
        uuid process_run_id FK
        string title
        string status
        string model_version
        boolean requires_human_approval
    }
    YIELD_PREDICTION {
        uuid id PK
        uuid wafer_lot_id FK
        uuid production_batch_id FK
        uuid wafer_id FK
        double predicted_yield_percent
        double lower_bound_percent
        double upper_bound_percent
        boolean advisory_only
    }
    MANUFACTURING_PROCESS {
        uuid id PK
        string code UK
        string name
        string process_type
    }
    AUDIT_LOG {
        uuid id PK
        string actor_username
        string action
        string entity_type
        string entity_id
        timestamp created_at
    }
```

> `AUDIT_LOG` is standalone (references actor/entity by identifier/value, not foreign keys) and is omitted from relation lines for clarity.

## 4. Domain Data Model Notes

- All business entities except `AuditLog` extend a shared `BaseEntity` with `id (UUID)`, `created_at`, `updated_at`.
- Optimistic locking (`@Version`) is used on `WaferLot`, `Inspection`, `QualityIncident`, `ProcessRecommendation`.
- `synthetic` flags distinguish seeded demo data from real/created records.
- JSON payloads (factors, evidence, constraints, targets) are stored as `text` columns and serialized via the utility JSON helper.

## 5. State Machines

### Lot / Wafer progression

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> IN_PROGRESS
    IN_PROGRESS --> ON_HOLD
    IN_PROGRESS --> COMPLETED
    ON_HOLD --> IN_PROGRESS
    IN_PROGRESS --> SCRAPPED
    COMPLETED --> [*]
    SCRAPPED --> [*]
```

### Inspection lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING_AI
    PENDING_AI --> AI_COMPLETE
    PENDING_AI --> AI_UNAVAILABLE
    PENDING_AI --> FAILED
    AI_COMPLETE --> NEEDS_REVIEW
    AI_COMPLETE --> REVIEWED
    NEEDS_REVIEW --> REVIEWED
    AI_UNAVAILABLE --> NEEDS_REVIEW
```

### Recommendation lifecycle

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> PENDING_APPROVAL
    PENDING_APPROVAL --> APPROVED
    PENDING_APPROVAL --> REJECTED
    APPROVED --> IMPLEMENTED
    APPROVED --> REVERTED
    REJECTED --> [*]
    IMPLEMENTED --> [*]
    REVERTED --> [*]
```

### Quality incident lifecycle

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> INVESTIGATING
    INVESTIGATING --> CONTAINMENT
    CONTAINMENT --> RESOLVED
    RESOLVED --> CLOSED
```

## 6. Security Design

| Control | Implementation |
|---------|----------------|
| Authentication | JWT HMAC-SHA, issuer + expiry, `JwtService` |
| Identity extraction | `JwtAuthenticationFilter` → `AuthPrincipal` |
| Authorization | `@PreAuthorize` role checks + authenticated `/api/**` |
| Rate limiting | `RateLimitFilter` (in-memory per-client windows) |
| CORS | `SecurityConfig` explicit origins, credentials off |
| Sessions | Stateless (`SessionCreationPolicy.STATELESS`) |
| CSRF | Disabled (bearer-token API, no cookies) |
| Headers | Frame options denied |
| Auditing | `AuditService` records actor/action/before/after/IP/UA |
| Upload safety | size, type, resolution checks; sha256; sanitized filenames |
| Error hygiene | messages never include stack traces to clients |

## 7. Non-Functional Characteristics

- **Portability:** runs on Windows/Linux/macOS; H2 for zero-setup local use.
- **Resilience:** AI outages degrade gracefully to `AI_UNAVAILABLE` instead of failing the request path.
- **Observability:** actuator health/info; AI service request timing header and structured logging.
- **Maintainability:** layered packages, DTO boundaries, shared base entity.
- **Extensibility:** AI service is independently versioned and swappable behind the `AiClient` contract.
