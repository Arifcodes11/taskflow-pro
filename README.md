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

- 🏢 **Multi-tenant workspaces** — every query membership-checked and tenant-scoped; a seeded second tenant proves isolation (403/404 across tenants)
- 👥 **Invites & roles** — Admin / Manager / Member, last-admin protection, single-use expiring invites
- 📋 **Projects & issues** — drag-and-drop Kanban, labels, assignees, comments, attachments, audit history, search & filters
- ⚡ **Live updates** — WebSocket broadcasts only within your workspace
- 🔐 **JWT + refresh rotation** — 15-min access tokens, hashed single-use refresh tokens, reuse revokes all sessions
- 📧 **Email queue** — transactional outbox + retry/backoff worker · 🔔 in-app notifications · 🧪 instant demo mode

## 🏗️ Architecture

Maven multi-module: `taskflow-rules` (Java 8 — RBAC matrix, workflow, SLA scoring) · `taskflow-notify` (Java 11 — email templates, backoff) · `taskflow-app` (Java 21 — Spring Boot 3.3, virtual threads, WebSocket, Redis cache, outbox). React 19 + TypeScript on Vercel; backend on Render; Neon PostgreSQL + Upstash Redis — **$0/month, no card**. Full design: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## 🔑 Demo accounts

All passwords: **`Demo@123`** — `admin@taskflow.app` · `manager@taskflow.app` · `member@taskflow.app` (Acme Product) · `outsider@taskflow.app` (Globex — proves tenant isolation). Public by design for portfolio review; never put real data in the demo workspace.

## 💻 Run locally

```bash
cd backend && mvn spring-boot:run -pl taskflow-app -am   # API :8080, H2 zero-config, JDK 21
cd frontend && npm install && npm run dev                # app :5173
cd backend && mvn test                                   # tenant isolation, auth, RBAC tests
docker compose up --build                                # full stack: Postgres + Redis
```

Env vars: `JWT_SECRET` (required in prod, 32+ chars), `DB_URL`/`DB_USERNAME`/`DB_PASSWORD`, `CACHE_TYPE=redis` + `REDIS_URL`, `CORS_ORIGINS`, `SMTP_*`, `VITE_API_URL`. Details: [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) · API: [Swagger UI](https://taskflow-pro-api-hr1a.onrender.com/swagger-ui.html).

## 🗺️ Roadmap

- [ ] Sprints & burndown · @mentions · S3-compatible attachment storage · OAuth login · custom issue statuses · plan limits

**Docs:** [Principles](docs/PRINCIPLES.md) · [Architecture](docs/ARCHITECTURE.md) · [Deployment](docs/DEPLOYMENT.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [Changelog](CHANGELOG.md)

---

<div align="center">

Built by **[Mohammed Arif](https://github.com/Arifcodes11)** · Software Engineer, Bengaluru

*Plan it. Assign it. Ship it.*

<img src="https://capsule-render.vercel.app/api?type=waving&height=90&color=0:FFB03A,55:C2410C,100:1B1512&section=footer" width="100%" alt="footer wave"/>

</div>
