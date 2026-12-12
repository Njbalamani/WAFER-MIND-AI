# Changelog

All notable changes to WaferMind-AI are documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026

### Added
- Professional repository restructuring with root and project-level documentation.
- Complete MIT License files at repository and project level (2026, N J Bala Manikantan).
- Architecture, system design, data flow, installation, API and deployment documentation.
- Mermaid architecture and workflow diagrams.
- Repository-level `.gitignore` hardening for runtime artifacts.

### Existing platform (preserved)
- React + TypeScript + Vite single-page frontend with role-aware navigation.
- Spring Boot backend with JWT auth, RBAC, rate limiting, audit logging and image storage.
- FastAPI AI service exposing defect classification, defect-pattern analysis, yield prediction,
  sensor anomaly detection, equipment risk scoring and process recommendations.
- Relational domain model for lots, wafers, batches, process runs, inspections, defects,
  equipment, maintenance, incidents, recommendations and yield predictions.
- Seeded synthetic demo dataset and default demo users for all roles.

### Known limitations
- AI services are transparent demonstration baselines; no production-validated accuracy is claimed.
- Flyway migration directory can be empty; PostgreSQL/Docker deployments require baseline migrations.
- Backend automated test coverage is minimal.
