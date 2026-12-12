# Deployment

This guide describes the deployment options that are **actually supported by the repository** and the steps required to run WaferMind-AI outside local development.

## 1. Components

| Component | Artifact | Runtime | Default port |
|-----------|----------|---------|--------------|
| Frontend | `frontend/dist` static bundle | Static host / reverse proxy | — |
| Backend | `wafermind-backend-1.0.0.jar` | Java 21 | `8080` |
| AI service | `ai-service` container image | Python 3.12 / Uvicorn | `8000` |
| Database | PostgreSQL | Managed/container | `5432` |
| Cache | Redis (optional) | Managed/container | `6379` |

## 2. Build Artifacts

### Backend

```bash
cd backend
mvn clean package
# produces target/wafermind-backend-1.0.0.jar
```

### Frontend

```bash
cd frontend
npm ci
npm run build
# produces frontend/dist
```

### AI service (Docker)

```bash
cd ai-service
docker build -t wafermind-ai:1.0.0 .
docker run --rm -p 8000:8000 wafermind-ai:1.0.0
```

The provided `Dockerfile` runs as a non-root user and includes a `/health` healthcheck.

## 3. Backend Profiles

| Profile | Database | Schema management | Use |
|---------|----------|-------------------|-----|
| `local` (default) | H2 file `./data/wafermind` | `ddl-auto: update` | Local development |
| `docker` | PostgreSQL (`DB_URL`) | Flyway (`ddl-auto: none`) | Container / production-style |

Run with a profile:

```bash
java -jar wafermind-backend-1.0.0.jar --spring.profiles.active=docker
```

### Docker profile environment

```bash
DB_URL=jdbc:postgresql://db:5432/wafermind
DB_USER=wafermind
DB_PASSWORD=<strong-password>
REDIS_HOST=redis
REDIS_PORT=6379
WAFERMIND_AI_BASE_URL=http://ai-service:8000
WAFERMIND_JWT_SECRET=<64+ random chars>
WAFERMIND_ADMIN_PASSWORD=<strong-password>
WAFERMIND_DEMO_DATA=false
WAFERMIND_ALLOWED_ORIGINS=https://your-frontend.example.com
WAFERMIND_STORAGE_DIR=/data/uploads
```

## 4. Database Migrations (important)

The Docker profile enables **Flyway** with `classpath:db/migration` and `ddl-auto: none`. The migration directory is currently **empty** in this repository. Before a production-style PostgreSQL deployment you must either:

1. **Author baseline Flyway migrations** that create the schema for all entities (recommended), or
2. **Temporarily** set `spring.jpa.hibernate.ddl-auto=update` for a first bring-up (not recommended for long-term production).

Local development is unaffected because the `local` profile uses H2 with `ddl-auto: update`.

## 5. Reverse Proxy Layout (recommended)

```mermaid
flowchart LR
    C["Client"] -->|HTTPS| P["Reverse proxy (TLS)"]
    P -->|"/"| S["Static frontend/dist"]
    P -->|"/api"| B["Backend :8080"]
    B -->|HTTP| A["AI service :8000"]
    B -->|JDBC| D[("PostgreSQL")]
```

Requirements:

- Terminate TLS at the proxy.
- Forward `/api` to the backend.
- Serve the SPA with a history fallback to `index.html`.
- Set `WAFERMIND_ALLOWED_ORIGINS` to the public frontend origin.
- Persist the uploads directory (`WAFERMIND_STORAGE_DIR`) as a volume.

## 6. Security Hardening

- Generate a long, random `WAFERMIND_JWT_SECRET` (≥ 32 bytes; 64+ recommended).
- Set a strong `WAFERMIND_ADMIN_PASSWORD`; disable demo seeding (`WAFERMIND_DEMO_DATA=false`).
- Run behind HTTPS; do not expose the AI service publicly (backend-to-backend only).
- Store DB/Redis credentials in a secrets manager.
- Back up PostgreSQL and the uploads volume.
- Monitor `/actuator/health` (health/info only are exposed).
- The in-memory rate limiter is per-instance; use a shared limiter for multi-replica deployments.

## 7. Local Production-Style Test (without Docker)

```bash
# AI
cd ai-service && uvicorn app.main:app --host 0.0.0.0 --port 8000

# Backend (custom port to match a built frontend served elsewhere)
cd backend
SERVER_PORT=8080 java -jar target/wafermind-backend-1.0.0.jar

# Frontend static preview
cd frontend && npm run build && npm run preview
```

## 8. Operational Checklist

- [ ] Backend health `UP`
- [ ] AI `/health` `ok`
- [ ] Login succeeds and `/api/auth/me` returns the user
- [ ] Dashboard loads seeded or real data
- [ ] Inspection upload succeeds and AI is reachable
- [ ] Uploads directory writable and persisted
- [ ] Database backed up
- [ ] Secrets rotated from demo defaults

## 9. Known Deployment Gaps

- No backend or frontend Dockerfiles and no orchestration manifest are included; only the AI service ships a `Dockerfile`.
- Flyway migrations are not yet authored (see §4).
- Rate limiting is in-memory (single instance).

These are documented intentionally so deployments do not assume capability that is not present.
