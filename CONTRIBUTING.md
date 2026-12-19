# Contributing to TaskFlow Pro

Thanks for helping. TaskFlow Pro is maintained by Mohammed Arif
([@Arifcodes11](https://github.com/Arifcodes11)). Please read
[docs/PRINCIPLES.md](docs/PRINCIPLES.md) first — it explains the design
rules (tenant isolation, layered backend, frontend/backend separation)
that reviews enforce.

## Branching

- `main` is the deployable branch. Do not commit directly to it if branch
  protection requires a PR.
- Short-lived branches: `feature/<slug>`, `fix/<slug>`, `docs/<slug>`,
  `refactor/<slug>`, `chore/<slug>`.

## Commits — Conventional Commits

```text
feat(backend): add workspace invite expiry
fix(frontend): retry refresh once on 401
docs: document deployment root directories
```

Types: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `ci`.
One concern per commit; explain *why* in the body when it is not obvious.

## Pull requests

1. Keep PRs small and single-concern. Split frontend, backend, and docs
   changes unless they must land together.
2. Fill in the PR template, link the issue, and add screenshots for UI
   changes.
3. Checks before requesting review:
   - `cd backend && mvn test`
   - `cd frontend && npm run build`
4. Tenant/RBAC/auth changes need negative tests (non-member or wrong role
   is rejected) — isolation regressions are the highest-severity bug class
   in this codebase.
5. A maintainer review is required before merge. Address comments with new
   commits; do not force-push over a review in progress without saying so.

## Local setup

See [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md): JDK 21 + Maven for
`backend/`, Node 20+ for `frontend/`, optional Docker Compose for
Postgres + Redis. Copy the `.env.example` files; never commit a filled
`.env`, tokens, or real personal data.

## Code style

- Java: 4-space indent, layered `controller → service → repository`;
  business rules that can be pure belong in `taskflow-rules` (Java 8, no
  Spring) with unit tests.
- TypeScript/React: 2-space indent, strict types, API access through the
  existing client layer; no secrets in frontend code or env.
- `.editorconfig` in the repo root encodes the basics — enable it in your
  editor.

## Reporting bugs and requesting features

Use the issue templates. For security problems, follow
[SECURITY.md](SECURITY.md) instead of opening a public issue. By
participating you agree to the [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
