# TaskFlow Pro — Architecture

TaskFlow Pro is a multi-tenant project-management SaaS: companies create
workspaces (tenants), invite members as Admin / Manager / Member, and
manage projects and issues with comments, labels, attachments, due dates,
live board updates, and an audit history.

- **Live app:** https://gettaskflowpro.vercel.app (Vercel, frontend)
- **API:** Spring Boot on Render (Docker, `backend/` root directory);
  health at `/api/health`, Swagger UI at `/swagger-ui.html`

## Repository layout — frontend / backend separation

```text
taskflow-pro/
├── frontend/                 # React 19 + TypeScript + Vite SPA (Vercel)
│   ├── src/                  # App.tsx, api.ts, demo.ts, types.ts, styles
│   ├── public/               # static assets
│   ├── vercel.json           # SPA rewrite for deep links
│   ├── .env.example          # VITE_API_URL only (no secrets in frontend)
│   └── README.md
├── backend/                  # Java multi-module Maven build (Render)
│   ├── taskflow-rules/       # Java 8  — pure rules, zero dependencies
│   ├── taskflow-notify/      # Java 11 — email/webhook payloads, retry
│   ├── taskflow-app/         # Java 21 — Spring Boot 3.3 API
│   ├── Dockerfile            # backend image (Render rootDir: backend)
│   ├── .env.example          # backend variable names only
│   └── README.md
├── docs/                     # principles, architecture, dev, deployment
│   └── screenshots/
├── docker-compose.yml        # local Postgres + Redis + backend
├── render.yaml               # Render service definition (rootDir: backend)
└── README.md
```

The split is a hard boundary: `frontend/` and `backend/` build, test, and
deploy independently. The frontend talks to the backend only over HTTPS
REST plus a workspace-scoped WebSocket, using `VITE_API_URL`. It contains
no secrets and no direct database/cache access. The backend never serves
frontend assets.

## Backend modules

| Module | Java | Responsibility |
|---|---|---|
| `taskflow-rules` | 8 | RBAC permission matrix, issue status workflow (`TODO → IN_PROGRESS → IN_REVIEW → DONE`), priority/SLA scoring, tenant slug validation. No Spring, no dependencies. |
| `taskflow-notify` | 11 | Email templates/message building, queue payloads, exponential-backoff retry policy, `java.net.http` webhook client. |
| `taskflow-app` | 21 | Spring Boot API: tenancy, auth, projects/issues, comments, labels, attachments, audit history, Redis cache, WebSocket, email outbox worker, seed data. Depends on both modules above. |

Layering inside `taskflow-app`: `controller → service → repository →
domain`, with DTOs, security, and configuration alongside. Controllers do
HTTP and validation only; services own transactions and tenant checks;
repositories own queries.

## Key design points

- **Multi-tenancy:** `TenantService.requireMembership()` guards every
  workspace-scoped endpoint and queries are scoped by `workspaceId`
  (e.g. `findByIdAndWorkspaceId`). Non-members get 403/404, never another
  tenant's data.
- **Auth:** JWT access tokens (15 minutes) with refresh-token rotation —
  refresh tokens are random, stored only as SHA-256 hashes, single-use;
  reusing a revoked token revokes all of the user's refresh tokens.
  BCrypt password hashing. Admin/Manager/Member RBAC from the rules
  module, enforced server-side.
- **Issues:** enforced status workflow, priorities, workspace labels,
  comments, attachments (multipart, 5 MB cap, bytes in DB, tenant-checked
  download), audit history, and optimistic locking (`@Version`; stale
  `PATCH` → 409). Search/filter/pagination via JPA Specifications.
- **Cache:** Redis (Upstash) via `@Cacheable` for dashboard/project lists,
  evicted on writes; `CACHE_TYPE=simple` in-memory fallback for local dev.
- **Realtime:** native WebSocket at `/ws` with JWT + tenant membership
  verified during the handshake; events broadcast only to that workspace's
  sessions.
- **Email:** transactional outbox — invites/assignments/comments write an
  `email_outbox` row in the same transaction; a scheduled worker drains it
  with backoff. Without SMTP it runs in labelled demo mode (log + mark
  sent). In-app notifications are stored separately.

## Frontend

React 19 + TypeScript + Vite with a custom design system: landing page,
auth with one-click demo fill and automatic refresh-token retry, workspace
switcher, dashboard, drag-and-drop Kanban board, issue drawer, members and
invites, and WebSocket live updates with reconnect backoff. A fully local
demo mode (persisted in `localStorage`, clearly banner-labelled) keeps the
public demo usable while the free-tier backend sleeps. Detail:
[`frontend/README.md`](../frontend/README.md).

## Data and deployment

PostgreSQL (Neon) is the source of truth; H2 is used for zero-config local
dev and tests. Redis (Upstash) is a cache, never the source of truth.
Hosting is free-tier only: Vercel (frontend) + Render Docker (backend) +
Neon + Upstash. See [DEPLOYMENT.md](DEPLOYMENT.md) and
[DEVELOPMENT.md](DEVELOPMENT.md).
