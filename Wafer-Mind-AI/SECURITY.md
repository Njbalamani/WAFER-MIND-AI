# Security Policy

## Supported Versions

| Version | Supported |
|---------|-----------|
| 1.0.x   | ✅ |

## Reporting a Vulnerability

Please do **not** open a public issue for security vulnerabilities.

Report security issues privately to the maintainer:

- GitHub: [@Njbalamani](https://github.com/Njbalamani)

Include, where possible:

- A description of the vulnerability and its impact
- Steps to reproduce
- Affected component (frontend / backend / ai-service)
- Any relevant logs or proof-of-concept (redact secrets)

You can expect an acknowledgement and a coordinated disclosure timeline.

## Security Model (Summary)

- **Authentication** — stateless JWT (HMAC-SHA, issuer-checked, expiry enforced).
- **Authorization** — role-based access control via method-level annotations.
- **Transport** — deploy behind TLS; the bundled services assume TLS termination at a proxy.
- **Rate limiting** — per-client minute windows, stricter for login.
- **CORS** — explicit origin allow-list, credentials disabled.
- **Secrets** — supplied via environment variables; only `.env.example` is tracked.
- **Uploads** — size, content-type and resolution validation; filenames sanitized.
- **AI** — advisory only; outputs never auto-applied; explicit human review paths.

## Deployment Hardening Checklist

- [ ] Set a strong, unique `WAFERMIND_JWT_SECRET` (≥ 32 bytes).
- [ ] Change `WAFERMIND_ADMIN_PASSWORD` from the demo default.
- [ ] Disable demo data (`WAFERMIND_DEMO_DATA=false`) outside local demos.
- [ ] Restrict `WAFERMIND_ALLOWED_ORIGINS` to trusted origins.
- [ ] Serve behind HTTPS with a reverse proxy.
- [ ] Store the database and Redis credentials in a secrets manager.
- [ ] Back up the uploads directory and database.
- [ ] Keep dependencies patched (Maven, npm, pip).

## Known Limitations

- Demo credentials and a development JWT secret are used by default for local runs.
- The AI service is a demonstration baseline, not a security boundary.
- Flyway migrations must be authored before production-style PostgreSQL use.
