<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&height=180&color=0:1B1512,55:C2410C,100:FFB03A&text=TASKFLOW%20PRO&fontSize=58&fontColor=FFFFFF&fontAlignY=38&desc=Work%2C%20beautifully%20in%20flow.&descAlignY=58&descSize=20&animation=fadeIn" width="100%" alt="TaskFlow Pro header wave"/>

<a href="https://gettaskflowpro.vercel.app">
  <img src="https://readme-typing-svg.demolab.com?font=Sora&weight=700&size=26&duration=2600&pause=900&color=FF6B3D&center=true&vCenter=true&width=780&lines=Plan+it.+Assign+it.+Ship+it.;Every+company+in+its+own+workspace;Live+board.+Live+updates.+Zero+leaks.;Java+21+%2B+Java+8+%2B+Java+11" alt="Plan it. Assign it. Ship it."/>
</a>

<p>
  <b>TaskFlow Pro</b> is a multi-tenant project management SaaS — a mini Jira/Linear where companies
  create workspaces, invite members, assign roles, and manage projects and issues in real time.
  <br/><i>One company's data never leaks to another. Proven by tests, not promises.</i>
</p>

<p>
  <a href="https://gettaskflowpro.vercel.app"><img src="https://img.shields.io/badge/%F0%9F%9A%80_Live_Demo-gettaskflowpro.vercel.app-FF5C39?style=for-the-badge&logo=vercel&logoColor=white" alt="Live demo"/></a>
  <a href="https://taskflow-pro-api-hr1a.onrender.com/swagger-ui.html"><img src="https://img.shields.io/badge/%F0%9F%93%96_API_Docs-Swagger-211712?style=for-the-badge&logo=swagger&logoColor=FF8A3D" alt="API docs"/></a>
  <a href="https://taskflow-pro-api-hr1a.onrender.com/api/health"><img src="https://img.shields.io/badge/%E2%9A%99%EF%B8%8F_API_Health-Render-2FD16B?style=for-the-badge&logo=render&logoColor=white" alt="API health"/></a>
  <a href="https://github.com/Arifcodes11/taskflow-pro/stargazers"><img src="https://img.shields.io/github/stars/Arifcodes11/taskflow-pro?style=for-the-badge&logo=github&color=FF8A3D&labelColor=211712" alt="GitHub stars"/></a>
</p>

<p>
  <img src="https://img.shields.io/badge/Java-8_%7C_11_%7C_21-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 8, 11 and 21"/>
  <img src="https://img.shields.io/badge/Spring_Boot-3.3-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot 3.3"/>
  <img src="https://img.shields.io/badge/Virtual_Threads-Java_21-C2410C?style=flat-square&logo=openjdk&logoColor=white" alt="Java 21 virtual threads"/>
  <img src="https://img.shields.io/badge/React_19-TypeScript-61DAFB?style=flat-square&logo=react&logoColor=111111" alt="React 19 and TypeScript"/>
  <img src="https://img.shields.io/badge/PostgreSQL-Neon-4169E1?style=flat-square&logo=postgresql&logoColor=white" alt="PostgreSQL on Neon"/>
  <img src="https://img.shields.io/badge/Redis-Upstash_Cache-DC382D?style=flat-square&logo=redis&logoColor=white" alt="Redis cache on Upstash"/>
  <img src="https://img.shields.io/badge/WebSocket-Live_Updates-FF8A3D?style=flat-square&logo=socketdotio&logoColor=white" alt="WebSocket live updates"/>
  <img src="https://img.shields.io/badge/JWT-Refresh_Rotation-000000?style=flat-square&logo=jsonwebtokens&logoColor=white" alt="JWT refresh rotation"/>
  <img src="https://img.shields.io/badge/Tests-14_Passing-2FD16B?style=flat-square&logo=junit5&logoColor=white" alt="14 tests passing"/>
  <img src="https://img.shields.io/badge/Hosting-%240_Free_Tier-211712?style=flat-square&logo=render&logoColor=FFB03A" alt="Zero-cost free-tier hosting"/>
</p>

<p>
  <a href="#-features">Features</a> ·
  <a href="#-backend-concepts-proven">Concepts proven</a> ·
  <a href="#%EF%B8%8F-architecture">Architecture</a> ·
  <a href="#-demo-accounts">Demo accounts</a> ·
  <a href="#-run-locally">Run locally</a> ·
  <a href="#-api-at-a-glance">API</a> ·
  <a href="#-roadmap">Roadmap</a>
</p>

</div>

> ⏳ **Free-tier note:** the backend sleeps after ~15 idle minutes, so the first request can take ~1 minute to wake it. The **“Explore live demo”** button works instantly with fully interactive local data meanwhile.

---

## ✨ Features

| | Feature | What it does |
|---|---|---|
| 🏢 | **Multi-tenant workspaces** | Every company gets its own workspace; every query is membership-checked and tenant-scoped |
| 👥 | **Invites & roles** | Invite by email with Admin / Manager / Member roles; last-admin protection |
| 📋 | **Projects & issues** | Statuses, priorities, assignees, labels, due dates, comments, attachments |
| 🗂️ | **Drag-and-drop Kanban** | Move cards between To do / In progress / In review / Done, optimistic UI |
| ⚡ | **Live updates** | WebSocket broadcasts issue changes to that workspace only — watch the board move |
| 🔐 | **JWT + refresh rotation** | 15-min access tokens; single-use hashed refresh tokens; reuse revokes all sessions |
| 🕘 | **Audit history** | Every create, edit, status change, assignment and comment is recorded |
| 🔎 | **Search & filters** | Full-text-ish search, status/priority/project/assignee/label filters, pagination, sorting |
| 📧 | **Email queue** | Transactional outbox + scheduled worker with retry/backoff (SMTP when configured) |
| 🔔 | **Notifications** | In-app notifications for invites, assignments and comments |
| 🎨 | **Premium UI** | Dark/light themes, animated landing, dashboard charts, skeleton loading, toasts |
| 🧪 | **Instant demo mode** | Fully interactive local demo — no backend needed to explore |

## 🧠 Backend concepts proven

- **Multi-tenancy** — `requireMembership()` guards every workspace-scoped endpoint; all queries also filter by `workspaceId`. A seeded second tenant (**Globex**) exists purely to prove isolation: its user gets `403` on Acme data, cross-tenant issue access is `404`, cross-tenant assignees are rejected.
- **Auth done properly** — BCrypt passwords, short-lived JWT access tokens, refresh tokens stored **hashed**, rotated on every use, and **reuse of a revoked token revokes the whole session family**.
- **RBAC** — a pure Java 8 permission matrix decides who can do what; the Spring layer enforces it server-side. The UI hides controls, but the API is the authority.
- **Optimistic locking** — issues carry `@Version`; a stale edit returns `409 Conflict` and the UI refreshes with a friendly message instead of silently overwriting a teammate.
- **Redis caching** — dashboard/project reads are `@Cacheable` with write eviction; `CACHE_TYPE=redis` + `REDIS_URL` (Upstash) in prod, simple in-memory cache locally so it runs with zero setup.
- **WebSocket live updates** — JWT + membership verified at handshake; events broadcast only to sessions of that workspace.
- **Email via queue** — notifications are written to an **outbox table in the same transaction** as the change, then a scheduled worker sends with exponential backoff. No lost emails if the process dies mid-request.
- **Three Java versions, one build** — Java 8 rules module (bytecode 52), Java 11 notify module (55), Java 21 app with **virtual threads** and record DTOs (65). Bytecode-verified.

## 🏗️ Architecture

```mermaid
flowchart LR
    subgraph Client
        FE["React 19 + TypeScript<br/>Vercel"]
    end
    subgraph Backend["Spring Boot 3.3 · Java 21 · Render"]
        API["REST API<br/>JWT + RBAC"]
        WS["WebSocket<br/>live updates"]
        OUT["Email outbox<br/>scheduled worker"]
        RULES["taskflow-rules<br/>Java 8"]
        NOTIFY["taskflow-notify<br/>Java 11"]
    end
    DB[("PostgreSQL<br/>Neon")]
    CACHE[("Redis cache<br/>Upstash")]
    SMTP["SMTP<br/>(optional)"]

    FE -->|"HTTPS · Bearer JWT"| API
    FE <-->|"wss · token + workspace"| WS
    API --> RULES
    API --> DB
    API --> CACHE
    API --> OUT
    OUT --> NOTIFY
    OUT --> SMTP
    WS --> DB
```

| Module | Java | Responsibility |
|---|---|---|
| `taskflow-rules` | **8** | RBAC permission matrix, issue status workflow, priority/SLA scoring, tenant slug validation — zero dependencies |
| `taskflow-notify` | **11** | Email templates, queue payloads, retry backoff policy, `java.net.http` webhook client |
| `taskflow-app` | **21** | Spring Boot API: tenancy, auth, projects/issues, cache, WebSocket, outbox, seed data |
| `frontend` | — | React 19 + TypeScript + Vite, custom design system, demo mode |

## 🔑 Demo accounts

All passwords: **`Demo@123`**

| Email | Role | Workspace |
|---|---|---|
| `admin@taskflow.app` | **Admin** | Acme Product |
| `manager@taskflow.app` | Manager | Acme Product |
| `member@taskflow.app` | Member | Acme Product |
| `outsider@taskflow.app` | Admin | Globex *(proves tenant isolation — cannot see Acme)* |

Try it: log in as admin, open the board in two tabs, drag a card in one — the other updates live. Then log in as outsider and notice Acme simply does not exist for them.

## 💻 Run locally

**Backend** (needs JDK 21; H2 in-memory by default, zero config):

```bash
cd backend
mvn spring-boot:run -pl taskflow-app -am
# API → http://localhost:8080 · Swagger → http://localhost:8080/swagger-ui.html
```

**Frontend:**

```bash
cd frontend
npm install
npm run dev
# App → http://localhost:5173
```

**Tests** (tenant isolation, refresh rotation + reuse revocation, RBAC, optimistic locking, search/pagination, invites, attachments):

```bash
cd backend && mvn test
```

**Full stack with Postgres + Redis:**

```bash
docker compose up --build
```

### Environment variables

| Variable | Purpose |
|---|---|
| `JWT_SECRET` | Signing secret (required in prod, 32+ chars) |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | Postgres (or single `DATABASE_URL`) |
| `CACHE_TYPE=redis` + `REDIS_URL` | Upstash Redis cache (default: in-memory) |
| `CORS_ORIGINS` | Allowed frontend origins |
| `SMTP_HOST` / `SMTP_USERNAME` / `SMTP_PASSWORD` / `EMAIL_FROM` | Real email (unset = demo mode: log + mark sent) |
| `VITE_API_URL` (frontend) | Backend base URL |

## 📡 API at a glance

```
POST   /api/auth/register · /login · /refresh · /logout      GET /api/auth/me
GET/POST /api/workspaces                                     PATCH /api/workspaces/{id}
GET    /api/workspaces/{id}/members                          POST /api/workspaces/{id}/invites
PATCH/DELETE /api/workspaces/{id}/members/{userId}           POST /api/invites/accept
GET    /api/workspaces/{id}/dashboard · /activity · /labels
GET/POST /api/workspaces/{wid}/projects                      PATCH/DELETE .../projects/{pid}
GET    /api/workspaces/{wid}/issues?q&status&priority&assigneeId&projectId&labelId&page&size&sort
POST   /api/workspaces/{wid}/issues                          GET/PATCH/DELETE .../issues/{id}
POST   .../issues/{id}/comments · /attachments               GET .../issues/{id}/audit
GET    /api/notifications                                    PATCH /api/notifications/{id}/read
WS     /ws?token=<jwt>&workspaceId=<id>                      GET /api/health
```

Full interactive docs: [Swagger UI](https://taskflow-pro-api-hr1a.onrender.com/swagger-ui.html).

## 🔒 Security

**Implemented**

- **Auth** — BCrypt passwords (min 8 chars), 15-minute JWT access tokens, refresh tokens stored only as SHA-256 hashes with single-use rotation; reusing a rotated token revokes every session for that user. Login errors are generic and timing-equalised (no account enumeration).
- **Rate limiting** — login (10 / 15 min per IP+email), register, refresh, invite-accept, invite and workspace creation are throttled with 429 responses.
- **Multi-tenancy / IDOR** — every workspace-scoped endpoint checks membership first and queries are tenant-scoped (projects, issues, comments, attachments, labels, activity, search); notifications are owner-scoped; assignees and labels must belong to the same workspace. WebSocket handshake verifies the JWT **and** workspace membership, and events never cross tenants.
- **RBAC** — Admin / Manager / Member permission matrix; only admins manage members/settings and only admins can grant the ADMIN role (a manager cannot invite an admin). Last-admin protection. Invites are single-use, expire in 7 days, and can only be accepted by the invited email address.
- **Headers / CSP** — frontend ships a Content-Security-Policy (`script-src 'self'`, `frame-ancestors 'none'`), `X-Frame-Options: DENY`, `nosniff`, referrer and permissions policies, HSTS (via `vercel.json`). API responses add `default-src 'none'` CSP, `Cache-Control: no-store`, `nosniff`, frame-deny and HSTS.
- **Attachments** — 5 MB cap enforced server-side, executable/scriptable types (HTML, SVG, JS, JSP, EXE, …) rejected, filenames sanitised (no path traversal or header injection), downloads always `Content-Disposition: attachment` with `nosniff` and an allowlisted content type.
- **Config** — in the `prod` profile the app refuses to start without a `JWT_SECRET` of 32+ bytes (no weak default), CORS defaults to the exact frontend origin (never `*`), H2 console is disabled, Actuator exposes only `health` with no details, and error responses never leak stack traces. Exact-origin CORS also applies to the WebSocket endpoint.
- **Input limits** — size caps on names, titles, descriptions, comments and label lists; optimistic locking (409) on concurrent issue edits.

**Honest limits (portfolio / free-tier trade-offs)**

- The **demo accounts above are public by design** so anyone can try the product. They live in their own seeded workspaces and cannot reach other tenants' data, but never put real data in the demo workspace.
- Rate limiting is **in-memory and per-instance** — right for the single free-tier instance; a multi-instance deployment would need a shared store (e.g. Redis).
- Access/refresh tokens are kept in `localStorage` (no cookie session), so XSS would be token theft — mitigated by the strict CSP and React's output escaping, but an httpOnly-cookie session is the production-grade next step.
- Swagger UI is intentionally public as API documentation; it exposes the API shape, not data — every endpoint still requires auth except health and auth itself.
- Attachments are stored in the database (5 MB cap) rather than object storage, and the schema uses Hibernate `ddl-auto: update` instead of versioned migrations.

## ☁️ Deployment (all free tier, no card)

| Piece | Service | Notes |
|---|---|---|
| Frontend | **Vercel** Hobby | SPA rewrite, `VITE_API_URL` points at Render |
| Backend | **Render** Free (Singapore) | Docker, Temurin 21, tuned for 512 MB |
| Database | **Neon** Free Postgres | `DB_URL` trio in Render env |
| Cache | **Upstash** Free Redis | `CACHE_TYPE=redis` + `REDIS_URL`; keys namespaced `taskflow:*` |

## 🛠️ Development & project structure

`frontend/` (React + Vite → Vercel) and `backend/` (Spring Boot → Render)
are separate deployables that talk only over the REST/WebSocket API.

| Guide | What it covers |
|---|---|
| [docs/PRINCIPLES.md](docs/PRINCIPLES.md) | Development principles: SOLID, DRY, KISS, YAGNI, security, testing |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Frontend/backend layout, modules, tenancy design |
| [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) | Local setup, env var names, tests |
| [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) | Vercel/Render root directories, free-tier notes, rollback |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Branching, Conventional Commits, PR process |
| [CHANGELOG.md](CHANGELOG.md) | Release history (Keep a Changelog) |
| [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) · [SECURITY.md](SECURITY.md) · [SUPPORT.md](SUPPORT.md) | Community, security reporting, help |

## 🗺️ Roadmap

- [ ] Sprints & story points, burndown chart
- [ ] @mentions in comments with email deep-links
- [ ] File storage on S3-compatible bucket (attachments currently in DB, 5 MB cap)
- [ ] OAuth login (Google/GitHub)
- [ ] Per-workspace custom issue statuses
- [ ] Billing-ready plan limits per tenant

---

<div align="center">

Built by **[Mohammed Arif](https://github.com/Arifcodes11)** · Java Backend Developer, Bengaluru

*Plan it. Assign it. Ship it.*

<img src="https://capsule-render.vercel.app/api?type=waving&height=90&color=0:0EA5B7,55:4C1D95,100:0B0620&section=footer" width="100%" alt="footer wave"/>

</div>
