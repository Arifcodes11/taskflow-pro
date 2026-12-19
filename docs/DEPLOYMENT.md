# Deploying TaskFlow Pro

Everything runs on free tiers with no card. Live app:
https://gettaskflowpro.vercel.app

## Topology

| Piece | Service | Root directory / notes |
|---|---|---|
| Frontend | Vercel Hobby | Root directory **`frontend/`**; Vite preset; `frontend/vercel.json` provides the SPA rewrite; env `VITE_API_URL` points at the Render API |
| Backend | Render Free (Singapore, Docker) | Root directory **`backend/`** (`render.yaml`: `rootDir: backend`, `dockerfilePath: ./Dockerfile`, health check `/api/health`) |
| Database | Neon Free Postgres | `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` (or `DATABASE_URL`) in Render env |
| Cache | Upstash Free Redis | `CACHE_TYPE=redis` + `REDIS_URL`; keys namespaced `taskflow:*`; in-memory fallback if absent |
| Email | SMTP (optional) | Unset = labelled demo mode (log + mark sent) |

The frontend/backend split in the repo maps 1:1 to these root directories.
Do not point Vercel at the repository root or Render at `frontend/` — the
builds will not find their manifests (`frontend/package.json`,
`backend/pom.xml` + `backend/Dockerfile`).

## Configuration

Set values only in the Vercel/Render dashboards. Names are documented in
`frontend/.env.example` and `backend/.env.example` and in
[DEVELOPMENT.md](DEVELOPMENT.md). `JWT_SECRET` must be a long random value
in production (Render can generate it; see `render.yaml`). After changing
`VITE_API_URL`, redeploy the frontend — Vite inlines it at build time.
`CORS_ORIGINS` on the backend must include the deployed frontend origin.

## How a deploy happens

Pushes to `main` trigger Vercel (frontend) and Render (backend) builds
from their root directories. Verify after each deploy: live URL loads,
demo login works, board loads, and `GET /api/health` on the backend
returns healthy. A docs-only change needs no redeploy to take effect on
GitHub, but the next scheduled/manual redeploy will pick it up harmlessly.

## Free-tier caveats (known, accepted)

- Render free services sleep when idle; the first API request can take a
  while. The frontend demo mode keeps the public demo explorable meanwhile.
- Vercel Hobby has a daily deployment limit; batch pushes instead of
  deploying every small commit.
- Neon/Upstash free quotas cap storage/commands; the cache is disposable
  and Postgres is the only source of truth.

## Rollback

Redeploy the previous known-good commit from the Vercel/Render dashboard
(or revert the commit on `main` and push). Database changes must stay
additive/backward-compatible so an older backend can run against the
current schema during a rollback.
