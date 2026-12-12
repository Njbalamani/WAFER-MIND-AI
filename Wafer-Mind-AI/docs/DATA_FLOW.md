# Data Flow

This document describes how data moves through WaferMind-AI, from user input through processing, storage and advisory inference. Diagrams are Mermaid and render on GitHub.

## 1. Context Diagram (Level 0)

```mermaid
flowchart LR
    USER["Fab user<br/>(operator / engineer / admin)"]
    SYSTEM(("WaferMind-AI"))
    DB[("Relational DB")]
    FS[("Image store")]
    REDIS[("Redis<br/>(optional)")]

    USER -->|"credentials, lots, images,<br/>telemetry, decisions"| SYSTEM
    SYSTEM -->|"dashboard, inspections,<br/>yield, risk, recommendations"| USER
    SYSTEM -->|"persist / query"| DB
    SYSTEM -->|"store / fetch images"| FS
    SYSTEM -->|"cache AI metadata"| REDIS
```

## 2. Level-1 Data Flow Diagram

```mermaid
flowchart TB
    subgraph Inputs
        CRED["Credentials"]
        LOT["Lot / wafer / batch data"]
        IMGU["Inspection image"]
        RUN["Process run + parameters"]
        TEL["Equipment telemetry"]
        DEC["Review / approval decisions"]
    end

    subgraph Process["WaferMind-AI"]
        AUTH["1. Authenticate & authorize"]
        TRACE["2. Manage traceability"]
        INSP["3. Run inspection"]
        AIP["4. Advisory inference"]
        QM["5. Quality management"]
        AN["6. Analytics & dashboard"]
        AUD["7. Audit logging"]
    end

    subgraph Stores
        DB[("Database")]
        FS[("Uploads")]
        RC[("Redis")]
    end

    subgraph Outputs
        DASH["Dashboard KPIs"]
        RESULT["Inspections & defects"]
        YLD["Yield predictions"]
        RISK["Equipment risk"]
        REC["Recommendations"]
        INC["Incidents"]
        TRAIL["Audit trail"]
    end

    CRED --> AUTH --> DB
    LOT --> TRACE --> DB
    IMGU --> INSP
    INSP --> FS
    INSP --> AIP --> RC
    AIP --> RESULT
    AIP --> YLD
    AIP --> RISK
    AIP --> REC
    RUN --> TRACE
    TEL --> AIP
    DEC --> QM --> DB
    INSP --> QM
    TRACE --> AN
    INSP --> AN
    YLD --> AN
    AN --> DB
    AN --> DASH
    AUTH & TRACE & INSP & QM --> AUD --> DB
    AUD --> TRAIL
```

## 3. Wafer Processing Workflow

```mermaid
flowchart LR
    A["Lot created"] --> B["Wafers registered"]
    B --> C["Production batch scheduled"]
    C --> D["Process run executed<br/>(stage + equipment + operator)"]
    D --> E["Process parameters recorded<br/>within/out-of-spec"]
    E --> F{"Stage complete?"}
    F -->|No| D
    F -->|Yes| G["Inspection performed"]
    G --> H["AI classification + defect capture"]
    H --> I["Human review / disposition"]
    I --> J["Yield prediction"]
    J --> K["Quality assessment / incident if needed"]
    K --> L["Reports & analytics"]
```

## 4. Defect Detection Workflow

```mermaid
flowchart TB
    U["Upload wafer image"] --> V["Validate type/size/resolution"]
    V --> W["Store image (sha256 key)"]
    W --> X["Send to AI classifier"]
    X --> Y["Feature extraction"]
    Y --> Z["Class scoring + softmax"]
    Z --> AA["Confidence / margin / uncertainty"]
    AA --> AB{"requiresReview?"}
    AB -->|Yes| AC["Queue for human review"]
    AB -->|No| AD["Advisory auto result"]
    AC --> AE["Reviewer confirms / dismisses defects"]
    AD --> AF["Persist inspection + defects"]
    AE --> AF
    AF --> AG["Feed yield & pattern analytics"]
```

## 5. Image Processing Pipeline

```mermaid
flowchart LR
    IN["Image bytes"] --> CHK{"Valid & within limits?"}
    CHK -->|No| ERR["4xx error"]
    CHK -->|Yes| GRAY["Grayscale + normalize"]
    GRAY --> STATS["Mean / std"]
    GRAY --> GRAD["Gradient → edge density, elongation"]
    GRAY --> BLOBS["Bright/dark blob counting"]
    GRAY --> ANOM["Anomaly map (vs gaussian blur)"]
    STATS & GRAD & BLOBS & ANOM --> SCORE["Class scores"]
    SCORE --> SOFT["Softmax probabilities"]
    SOFT --> DEC["Decision + severity"]
    DEC --> LOC["8×8 localization grid"]
    LOC --> QUAL["Image quality + warnings"]
    QUAL --> OUT["ClassificationResponse"]
```

## 6. Yield Prediction Data Flow

```mermaid
flowchart TB
    REQ["Yield request (lot/batch/wafer)"] --> AGG["Aggregate features"]
    AGG --> F1["Defect density & severity index"]
    AGG --> F2["Particle count"]
    AGG --> F3["Process out-of-spec rate"]
    AGG --> F4["Equipment risk average"]
    AGG --> F5["Inspection coverage %"]
    AGG --> F6["Process completion %"]
    AGG --> F7["Historical product yield"]
    F1 & F2 & F3 & F4 & F5 & F6 & F7 --> MODEL["Weighted-linear baseline"]
    MODEL --> OUT["predicted yield<br/>lower/upper bounds<br/>confidence + uncertainty<br/>factor explanations"]
    OUT --> SAVE["Persist YieldPrediction"]
    SAVE --> UI["Yield analytics & dashboard"]
```

## 7. Equipment Risk Data Flow

```mermaid
flowchart LR
    TEL["Telemetry batch"] --> STORE["Store telemetry rows"]
    STORE --> WIN["Load recent window"]
    WIN --> Z["Robust z-score per sensor"]
    WIN --> DRIFT["Drift (first vs last third)"]
    Z & DRIFT --> RISK["Logistic risk aggregation"]
    RISK --> OUT["risk score/band<br/>failure probability<br/>drivers + action"]
    OUT --> EQ["Update equipment risk fields"]
    OUT --> UI["Equipment page & dashboard"]
```

## 8. Quality Control Workflow

```mermaid
flowchart TB
    DET["Defect / excursion detected"] --> OPEN["Open incident"]
    OPEN --> INV["Investigate"]
    INV --> CONT["Containment action"]
    CONT --> RES["Resolution"]
    RES --> CLOSE["Close incident"]
    DET --> AUD["Audit entries"]
    OPEN & CONT & RES & CLOSE --> AUD
    CLOSE --> REPORT["Lot quality report"]
```

## 9. AI/ML Model Workflow

```mermaid
flowchart LR
    A["Request"] --> B["Schema validation (Pydantic)"]
    B --> C["Deterministic heuristic model"]
    C --> D["Compute advisory result"]
    D --> E["Attach model version + disclaimer"]
    E --> F["Typed response"]
    F --> G["Backend persists result"]
    G --> H["Human review / decision"]
```

## 10. Data Classification

| Data | Sensitivity | Handling |
|------|-------------|----------|
| Credentials | High | BCrypt hashes only; never returned |
| JWT secret | High | Environment variable only |
| Wafer/process records | Internal | Authenticated access; audited mutations |
| Inspection images | Internal | Filesystem storage, SHA-256 keyed, size-limited |
| AI outputs | Advisory | Persisted with model version and disclaimer |
| Audit log | Internal | Append-style; actor + before/after snapshots |
| Demo/synthetic data | Low | Flagged via `synthetic`, disable in production |
