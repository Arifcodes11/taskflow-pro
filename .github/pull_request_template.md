## Summary

<!-- What changed and why? Link the issue this closes, e.g. Closes #123. -->

## Type of change

- [ ] `feat` — new feature
- [ ] `fix` — bug fix
- [ ] `docs` — documentation only
- [ ] `refactor` / `test` / `chore` — no behaviour change

## Checklist

- [ ] Backend tests pass (`cd backend && mvn test`) or change is docs-only
- [ ] Frontend build passes (`cd frontend && npm run build`) or change is docs-only
- [ ] Tenant isolation / RBAC impact considered; negative test added if touched
- [ ] Frontend/backend boundary respected (no secrets or DB access in `frontend/`)
- [ ] No secrets, tokens, or real personal data added; `.env` files untouched
- [ ] Docs/README/CHANGELOG updated if behaviour or setup changed
- [ ] Change is scoped to one concern and follows [docs/PRINCIPLES.md](docs/PRINCIPLES.md)

## Screenshots / notes

<!-- For UI changes, add before/after screenshots. Note anything reviewers
     should test manually. -->
