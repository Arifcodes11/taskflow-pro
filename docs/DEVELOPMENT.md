# Developing TaskFlow Pro

## Prerequisites

- JDK 21 (backend app; the rules/notify modules target Java 8/11 bytecode)
- Maven 3.9+
- Node.js 20+ and npm (frontend)
- Optional: Docker, for the full Postgres + Redis stack

## Repository structure

`frontend/` (React + Vite, Vercel) and `backend/` (Spring Boot, Render)
are independent deployables — see [ARCHITECTURE.md](ARCHITECTURE.md) for
the full tree and [PRINCIPLES.md](PRINCIPLES.md) for how changes should be
made. Work in the half you are changing; cross-cutting changes update both
READMEs/docs in the same PR.

## Backend

Zero-config local start (H2 in-memory, in-memory cache):

```bash
cd backend
mvn spring-boot:run -pl taskflow-app -am
# API → http://localhost:8080 · Swagger → http://localhost:8080/swagger-ui.html
```

Tests (tenant isolation, refresh rotation/reuse, RBAC, optimistic
locking, search/pagination, invites, attachments):

```bash
cd backend && mvn test
```

## Frontend

```bash
cd frontend
npm install
cp .env.example .env   # VITE_API_URL=http://localhost:8080
npm run dev            # http://localhost:5173
npm run build          # type-check + production build
npm run preview        # preview the production build on :4173
```

## Full stack with Postgres + Redis

```bash
docker compose up --build
```

## Environment variables (names only)

Real values live in the hosting dashboards / your local `.env` — never in
git. Templates: `backend/.env.example`, `frontend/.env.example`. There is
intentionally no root `.env.example`: each deployable owns its own config.

| Variable | Where | Purpose |
|---|---|---|
| `VITE_API_URL` | frontend | Backend base URL, no trailing slash |
| `JWT_SECRET` | backend | Signing secret (required in prod, 32+ chars) |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | backend | Postgres (or single `DATABASE_URL`) |
| `CACHE_TYPE` + `REDIS_URL` | backend | `redis` for Upstash; default in-memory |
| `CORS_ORIGINS` | backend | Allowed frontend origins |
| `SMTP_HOST` / `SMTP_PORT` / `SMTP_USERNAME` / `SMTP_PASSWORD` / `EMAIL_FROM` | backend | Real email; unset = labelled demo mode |
| `PORT` | backend | Listen port (set by Render in production) |

## Demo data

Seeded demo accounts and the second (Globex) tenant are documented in the
root README. Demo credentials are for the public demo only — never reuse
them elsewhere, and never seed real personal data.

## Before opening a PR

1. `cd backend && mvn test` passes.
2. `cd frontend && npm run build` passes.
3. New behaviour has a test; tenant/RBAC changes include a negative test
   (non-member / wrong role is rejected).
4. No secrets added; docs updated if setup or behaviour changed.
5. Conventional Commit message; see [CONTRIBUTING.md](../CONTRIBUTING.md).
