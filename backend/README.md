# TaskFlow Pro — Backend

Multi-tenant project management SaaS (mini Jira/Linear): companies create **workspaces** (tenants),
invite members with **Admin / Manager / Member** roles, and manage **projects and issues** with
comments, labels, attachments, due dates and a full audit history.

## Architecture — three Maven modules, three Java versions

| Module | Java | What it proves |
|---|---|---|
| `taskflow-rules` | **8** | Pure business rules, no Spring: RBAC permission matrix, issue status workflow, priority/SLA scoring, tenant slug validation |
| `taskflow-notify` | **11** | Email message builder + templates, queue payload, exponential-backoff retry policy, `java.net.http` webhook client |
| `taskflow-app` | **21** | Spring Boot 3.3.5, virtual threads, records for DTOs, JPA, Spring Security, WebSocket, Redis cache |

## Backend concepts, and where they live

- **Multi-tenancy** — `TenantService.requireMembership()` guards every workspace-scoped endpoint;
  every query is additionally scoped by `workspaceId` (e.g. `findByIdAndWorkspaceId`), so a
  non-member gets 403/404 and never another tenant's data. Proven by tests + the seeded second
  tenant (**Globex**, `outsider@taskflow.app`) whose issue Acme users cannot see.
- **JWT + refresh rotation** — 15-minute access tokens; refresh tokens are random, stored only as
  SHA-256 hashes, single-use. Using one revokes it and issues a new pair in the same family;
  **reusing a revoked token revokes all of the user's refresh tokens** (theft detection).
  BCrypt password hashing. (`AuthService`)
- **RBAC** — Admin: workspace settings, members/roles, everything. Manager: projects CRUD,
  invites, delete issues. Member: create/edit issues, comment. Matrix lives in `taskflow-rules`
  (`Permissions`) and is enforced server-side on every mutation.
- **Issues** — status workflow (`TODO → IN_PROGRESS → IN_REVIEW → DONE`, enforced), priorities,
  assignee (must be a workspace member), due dates, workspace labels (many-to-many), comments,
  attachments (multipart, 5 MB limit, bytes in DB, tenant-checked download), audit history for
  every create/update/comment/attachment.
- **Optimistic locking** — `@Version` on `Issue`; `PATCH` requires the current `version` and a
  stale write returns **409 Conflict**.
- **Search / filter / pagination** — `GET /api/workspaces/{id}/issues?q=&status=&priority=&assigneeId=&projectId=&labelId=&page=&size=&sort=createdAt,desc`
  via JPA Specifications.
- **Redis caching** — `@Cacheable` dashboard + project lists, evicted on writes. Default
  `CACHE_TYPE=simple` (in-memory, zero-config local); set `CACHE_TYPE=redis` + `REDIS_URL`
  (Upstash free tier, `rediss://…`) in production. The app starts fine with no Redis running.
- **WebSocket live updates** — native WebSocket at `/ws?token=<jwt>&workspaceId=<id>`; JWT and
  tenant membership are verified during the handshake, and issue/comment events are broadcast
  only to sessions of that workspace: `{type, workspaceId, issueId, message, at}`.
- **Email via queue (transactional outbox)** — invites, assignments and comments write an
  `email_outbox` row in the same transaction; a scheduled worker drains it with exponential
  backoff (`RetryPolicy` from `taskflow-notify`). With `SMTP_HOST` set it sends real mail via
  JavaMail; without SMTP it runs in **demo mode** (logs the email, marks it SENT). In-app
  notifications are stored separately (`GET /api/notifications`).
- **Invites** — email + role + token + 7-day expiry. If the user already exists they are added
  immediately (`ACCEPTED`); otherwise `PENDING` until they sign up and
  `POST /api/invites/accept {token}` (token is also queued by email).

## Run locally (zero config)

Requires JDK 21 + Maven 3.9. Default profile uses in-memory H2 and in-memory cache:

```bash
cd backend
mvn test                      # rules + notify + app integration tests
mvn -pl taskflow-app -am spring-boot:run
# API: http://localhost:8080/api/health   Swagger: http://localhost:8080/swagger-ui.html
```

## Demo accounts (seeded idempotently, `SEED_DEMO=true`)

| Email | Password | Role |
|---|---|---|
| `admin@taskflow.app` | `Demo@123` | ADMIN of **Acme Product** |
| `manager@taskflow.app` | `Demo@123` | MANAGER |
| `member@taskflow.app` | `Demo@123` | MEMBER |
| `outsider@taskflow.app` | `Demo@123` | ADMIN of **Globex** (second tenant) |

Acme Product ships with 3 projects, 12 issues across statuses/priorities, labels and comments.

## Environment variables (production, free tiers — no card)

See `.env.example`. Key ones: `JWT_SECRET`, `CORS_ORIGINS`,
`DB_URL`/`DB_USERNAME`/`DB_PASSWORD` (Neon Postgres) **or** a single
`DATABASE_URL=postgresql://user:pass@host/db?sslmode=require`,
`CACHE_TYPE=redis` + `REDIS_URL` (Upstash), optional `SMTP_*` + `EMAIL_FROM`, `PORT`.
Schema is created with Hibernate `ddl-auto: update`.

## Docker / Render

`Dockerfile` builds with `maven:3.9-eclipse-temurin-21`, runs on `eclipse-temurin:21-jre-alpine`
as a non-root user, tuned for Render's free 512 MB instance, healthcheck on `/api/health`.

## API summary

```
POST /api/auth/register|login|refresh|logout      GET  /api/auth/me        GET /api/health
GET/POST /api/workspaces                           GET/PATCH /api/workspaces/{id}
GET  /api/workspaces/{id}/members                  POST /api/workspaces/{id}/invites
PATCH/DELETE /api/workspaces/{id}/members/{userId} POST /api/invites/accept
GET  /api/workspaces/{id}/dashboard|activity|labels   POST /api/workspaces/{id}/labels
GET/POST /api/workspaces/{wid}/projects            PATCH/DELETE .../projects/{pid}
GET/POST /api/workspaces/{wid}/issues              GET/PATCH/DELETE .../issues/{id}
POST .../issues/{id}/comments                      POST .../issues/{id}/attachments
GET  .../issues/{id}/attachments/{aid}             GET  .../issues/{id}/audit
GET  /api/notifications                            PATCH /api/notifications/{id}/read
WS   /ws?token=<jwt>&workspaceId=<id>
```

Errors are JSON: `{ "error": "...", "message": "...", "status": 409 }`.
