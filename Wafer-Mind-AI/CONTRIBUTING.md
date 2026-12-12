# Contributing to WaferMind-AI

Thank you for your interest in improving WaferMind-AI. This document describes how to contribute effectively.

## Getting Started

1. Fork the repository and clone your fork.
2. Create a focused branch from `main`:
   ```bash
   git checkout -b feature/<short-description>
   ```
3. Follow the setup steps in [`docs/INSTALLATION.md`](docs/INSTALLATION.md).
4. Make your change, add or update tests, and run the validation commands below.

## Project Structure

| Path | Contents |
|------|----------|
| `frontend/` | React + TypeScript + Vite SPA |
| `backend/` | Spring Boot (Java 21) API |
| `ai-service/` | FastAPI (Python 3.12) inference service |
| `docs/` | Architecture, design, API and deployment documentation |
| `scripts/` | Local helper scripts |

## Development Standards

- **Match existing style.** Follow the conventions of the surrounding code.
- **No secrets.** Never commit `.env` files, tokens, keys or credentials.
- **Advisory AI.** Do not introduce features that auto-apply model output; keep human review explicit.
- **No fabricated metrics.** Do not claim accuracy/performance that is not measured and reproducible.
- **Small, focused changes.** One logical change per pull request.

## Validation Before Submitting

Run the checks that apply to your change:

```bash
# AI service
cd ai-service && pytest -q

# Backend
cd backend && mvn test

# Frontend
cd frontend && npm run build
```

## Commit Messages

Use concise, conventional-style messages, for example:

```
feat: add lot quality report export
fix: correct yield trend ordering
docs: clarify equipment risk model card
```

## Pull Requests

- Describe **what** changed and **why**.
- Reference related issues.
- Include screenshots for UI changes.
- Confirm the validation commands you ran.

## Code of Conduct

By participating, you agree to follow the [Code of Conduct](CODE_OF_CONDUCT.md).

## License

By contributing, you agree that your contributions are licensed under the MIT License.
