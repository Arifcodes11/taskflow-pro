# TaskFlow Pro — Frontend

Premium React 19 + TypeScript + Vite frontend for **TaskFlow Pro**, a multi-tenant
project management SaaS (mini Jira / Linear) by Mohammed Arif.

## Run locally

```bash
npm install
cp .env.example .env   # VITE_API_URL=http://localhost:8080
npm run dev            # http://localhost:5173
npm run build          # type-check + production build
npm run preview        # preview the production build on :4173
```

## What is inside

- **Landing page** — animated live Kanban preview, feature grid, how-it-works,
  role cards, dark/light theme toggle (persisted, dark by default).
- **Auth** — login / sign-up with one-click demo-account fill
  (`admin@taskflow.app` / `Demo@123`), JWT access token + rotating refresh token
  (a 401 triggers one refresh, stores the new pair, retries once).
- **App shell** — workspace switcher + create workspace (tenant isolation is
  visible: switching reloads everything), global search, notifications with
  mark-as-read, live-connection indicator, user menu.
- **Dashboard** — stat cards, status donut + priority bars (pure SVG/CSS),
  issues assigned to me, recent activity.
- **Board** — 4-column Kanban (To do / In progress / In review / Done) with
  HTML5 drag-and-drop, per-column quick-create, project filter.
- **Issues** — server-side search, status/priority/project/assignee filters and
  pagination.
- **Issue drawer** — edit everything (title, description, status, priority,
  project, assignee, due date, labels), comments, attachments (upload/download),
  audit-history timeline, delete with confirm, and a friendly
  “Someone else updated this — refreshed” message on optimistic-lock `409`.
- **Projects** — colour-coded cards with progress, create/edit/delete
  (Admin/Manager).
- **Members** — role badges, email invites with a copyable invite link
  (`/?invite=TOKEN`, auto-accepted after login), role changes and member
  removal (Admin only; Members see a read-only note).
- **Live updates** — WebSocket to `{VITE_API_URL}/ws?token=…&workspaceId=…`
  with reconnect backoff; incoming events toast and refresh the board.

## Demo mode

“Explore live demo” (also auto-entered if you log in with the demo account
while the backend is unreachable) runs a **fully interactive local demo**:
two seeded workspaces (Admin in one, Member in the other), projects, issues,
members, labels, comments, attachments, activity and notifications persisted
in `localStorage`. Every mutation works — board drag, create/edit/delete,
comments, projects, invites, role changes. A banner makes the mode clear,
with **Reset demo** and **Exit demo** actions. This keeps the public Vercel
demo working even when the free backend is asleep.

## Environment

| Variable       | Meaning                                             |
| -------------- | --------------------------------------------------- |
| `VITE_API_URL` | API base URL, no trailing slash. Default `http://localhost:8080`. The app calls `{VITE_API_URL}/api/…` and `{ws}/ws?…`. |

`vercel.json` contains the SPA rewrite so deep links work on Vercel.
