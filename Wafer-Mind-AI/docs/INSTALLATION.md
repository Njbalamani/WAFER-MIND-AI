# Installation

Complete setup guide for running WaferMind-AI locally.

## 1. Prerequisites

| Tool | Minimum | Notes |
|------|---------|-------|
| Java JDK | 21 | Backend requires Java 21 |
| Maven | 3.9 | Build and run backend |
| Node.js | 18 (20+ recommended) | Frontend build/dev |
| npm | bundled with Node | Dependency management |
| Python | 3.12 | AI service |
| Git | any recent | Source control |

Optional: Docker (for the AI container image and PostgreSQL), Redis (AI metadata cache).

## 2. Repository Layout

```
Wafer-Mind-AI/
├── backend/      Spring Boot API (Java 21)
├── frontend/     React + Vite SPA
├── ai-service/   FastAPI inference service
├── docs/         Documentation and images
├── scripts/      Local helper scripts
├── .env.example  Environment template
└── .gitignore
```

## 3. Environment Variables

```bash
# from the project root
cp .env.example .env
```

| Variable | Default | Notes |
|----------|---------|-------|
| `WAFERMIND_JWT_SECRET` | dev placeholder | Must be ≥ 32 bytes |
| `WAFERMIND_ADMIN_PASSWORD` | `ChangeMe!123` | Seed/demo password |
| `WAFERMIND_DEMO_DATA` | `true` | Seed demo dataset |
| `WAFERMIND_AI_BASE_URL` | `http://localhost:8000` | AI service URL |
| `WAFERMIND_AI_ENABLED` | `true` | Toggle AI |
| `WAFERMIND_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:8080` | CORS |
| `WAFERMIND_STORAGE_DIR` | `./data/uploads` | Image storage |
| `WAFERMIND_JOBS_ENABLED` | `true` | Background risk job |
| `SERVER_PORT` | `8080` | Backend port |
| `VITE_API_BASE` | empty | Frontend override |

The backend reads these as Spring properties (`wafermind.*`); the defaults above are also defined in `backend/src/main/resources/application.yml`.

## 4. AI Service Setup

```bash
cd ai-service
python -m venv .venv

# Windows
.venv\Scripts\activate
# macOS / Linux
source .venv/bin/activate

pip install -r requirements.txt
# Optional heavy ML extras (not needed by the baseline endpoints)
# pip install -r requirements-ml.txt

uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Verify:

```bash
curl http://localhost:8000/health
curl http://localhost:8000/api/v1/models
```

## 5. Backend Setup

```bash
cd backend

# development (local H2 profile)
mvn spring-boot:run

# or build and run a fat jar
mvn clean package
java -jar target/wafermind-backend-1.0.0.jar
```

Verify:

```bash
curl http://localhost:8080/actuator/health
```

The default `local` profile uses an H2 file database under `backend/data/` and seeds demo data.

## 6. Frontend Setup

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The dev server proxies `/api` to `http://localhost:18080` by default (`vite.config.ts`). The backend default is `8080`; align the proxy target or start the backend on `18080`:

```bash
# Windows PowerShell
$env:SERVER_PORT=18080; mvn spring-boot:run
```

Alternatively, run the backend on `8080` and update the Vite proxy target to `http://localhost:8080`, or set `VITE_API_BASE=http://localhost:8080`.

## 7. Demo Accounts

When `WAFERMIND_DEMO_DATA=true`, the following users are seeded with the configured admin password (`ChangeMe!123` by default):

| Username | Role |
|----------|------|
| `admin` | ADMIN |
| `operator` | OPERATOR |
| `process` | PROCESS_ENGINEER |
| `quality` | QUALITY_ENGINEER |
| `maintenance` | MAINTENANCE_ENGINEER |

## 8. Recommended Startup Order

1. AI service (`:8000`)
2. Backend (`:8080`)
3. Frontend (`:5173`)

The backend's AI health checks succeed only after the AI service is running.

## 9. Verifying the Installation

1. Backend health returns `{"status":"UP"}`.
2. `POST /api/auth/login` with `admin` returns a JWT.
3. The dashboard loads seeded KPIs.
4. `GET /api/ai/health` (authenticated) returns the AI service status.

## 10. Common Setup Issues

| Issue | Fix |
|-------|-----|
| `mvn` not found | Install Maven 3.9+ and add to PATH |
| `WAFERMIND_JWT_SECRET must be at least 32 bytes` | Use a longer secret |
| Frontend 404/connection refused | Start backend; align proxy/port |
| AI unavailable | Start AI service; confirm `WAFERMIND_AI_BASE_URL` |
| CORS blocked | Add origin to `WAFERMIND_ALLOWED_ORIGINS` |
