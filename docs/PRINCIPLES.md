# TaskFlow Pro — Development Principles

These principles describe how TaskFlow Pro is built today and how changes
should be made. They are deliberately practical: each one points at real
code in this repository rather than abstract advice. The same spirit is
documented for the sibling project Bayzo; this file is tailored to
TaskFlow Pro's multi-tenant SaaS design.

Live app: https://gettaskflowpro.vercel.app · Repository layout and system
design: [ARCHITECTURE.md](ARCHITECTURE.md)

## 1. SOLID

- **Single responsibility:** each Maven module owns one job —
  `taskflow-rules` (pure rules), `taskflow-notify` (email/webhook payloads
  and retry policy), `taskflow-app` (Spring Boot API). Inside the app,
  controllers handle HTTP, services own use-cases, repositories own queries.
- **Open/closed:** issue status transitions live in one workflow definition
  in `taskflow-rules`; adding a status means extending that definition and
  its tests, not scattering `if` checks through controllers.
- **Liskov / interface segregation:** small, purpose-built interfaces at
  boundaries (cache, email sending) so in-memory/demo implementations can
  stand in for Redis/SMTP without changing callers.
- **Dependency inversion:** business rules depend on nothing — the Java 8
  rules module has zero framework dependencies. The Spring app depends on
  the rules, never the reverse.

## 2. DRY — Don't Repeat Yourself

One source of truth per rule. The Admin/Manager/Member permission matrix
exists once (`Permissions` in `taskflow-rules`) and is enforced server-side
on every mutation; the frontend may hide buttons, but it never re-implements
the matrix as the authority. Tenant scoping is likewise centralised:
`TenantService.requireMembership()` plus workspace-scoped queries such as
`findByIdAndWorkspaceId`, instead of ad-hoc checks per endpoint.

## 3. KISS — Keep It Simple

Prefer the boring solution that fits the free-tier stack: a scheduled
worker draining an email outbox table instead of a message broker, JPA
Specifications for search/filter/pagination instead of a search cluster,
native WebSocket instead of a realtime platform. Complexity must earn its
place with a measured problem.

## 4. YAGNI — You Aren't Gonna Need It

The roadmap (sprints, @mentions, OAuth, billing limits) stays a roadmap
until there is a real need. Attachments are stored in the database with a
5 MB cap today; object storage is added only when that cap actually hurts.
Do not build abstractions for hypothetical second implementations.

## 5. Separation of concerns / layered architecture

`frontend/` and `backend/` are separate deployables with separate
READMEs, builds, and hosting (Vercel vs Render). They communicate only over
the REST/WebSocket API (`VITE_API_URL`); the frontend holds no secrets and
no database access. Inside the backend the layering is
`controller → service → repository → domain`, with DTOs at the API edge so
persistence entities are never serialised directly.

## 6. Twelve-Factor App

- **Config in the environment:** `JWT_SECRET`, `DB_URL`/`DB_USERNAME`/
  `DB_PASSWORD` (or `DATABASE_URL`), `CACHE_TYPE`/`REDIS_URL`,
  `CORS_ORIGINS`, SMTP settings — names documented in
  `backend/.env.example`, values never committed.
- **Backing services as attached resources:** Neon Postgres and Upstash
  Redis can be swapped by changing env vars; locally H2 and the in-memory
  cache give a zero-config start.
- **Stateless processes:** auth is JWT-based (15-minute access tokens,
  rotating refresh tokens stored as SHA-256 hashes), so the API can
  restart or scale without session affinity.
- **Dev/prod parity:** `docker-compose.yml` runs Postgres + Redis +
  backend the same way production wires them.

## 7. Secure by design

- Tenant isolation is a security boundary, not a filter: every
  workspace-scoped query includes the workspace, and a non-member gets
  403/404 — never another tenant's data. The seeded second tenant exists
  partly to prove this in tests.
- Refresh-token reuse revokes the whole token family (theft detection);
  passwords are BCrypt-hashed; secrets come only from the environment.
- RBAC is enforced server-side on every mutation; optimistic locking
  (`@Version`, stale write → 409) prevents silent lost updates.
- Validate input at the boundary, cap uploads (attachments 5 MB,
  tenant-checked download), and never log tokens or passwords.
  Report vulnerabilities per [SECURITY.md](../SECURITY.md).

## 8. Testing

Tests protect behaviour, not implementation: tenant isolation, refresh
rotation and reuse revocation, RBAC, optimistic locking, search/
pagination, invites, and attachments are covered by the backend suite
(`cd backend && mvn test`, JUnit 5 + Spring Security Test). Pure rules in
`taskflow-rules`/`taskflow-notify` are unit-tested without Spring, which
keeps them fast. A bug fix should arrive with a test that fails without it.

## 9. Conventional Commits and PR reviews

Commits follow Conventional Commits (`feat:`, `fix:`, `docs:`,
`refactor:`, `test:`, `chore:`), scoped where useful
(e.g. `feat(backend): ...`). Work happens on short-lived
`feature/*`/`fix/*`/`docs/*` branches and lands through a reviewed pull
request — see [CONTRIBUTING.md](../CONTRIBUTING.md). Reviewers check, in
order: tenant/security impact, correctness, tests, then style. Small,
single-concern PRs get reviewed; sprawling ones get split.

## 10. Honest product behaviour

Demo mode is labelled as demo mode: the frontend's local demo and the
backend's log-only email (when SMTP is unset) say what they are instead of
pretending to be production. Degradation is explicit — if Redis or SMTP is
absent the app still starts, with the fallback visible in behaviour and
docs, never silently wrong data.
