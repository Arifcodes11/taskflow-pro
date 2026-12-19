# Changelog

All notable changes to TaskFlow Pro are documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project aims to follow [Semantic Versioning](https://semver.org/spec/v2.0.0.html).
No version tags have been published yet, so entries are grouped under
Unreleased until a first tagged release is cut.

## [Unreleased]

### Added

- Professional development structure: `docs/` (principles, architecture
  with the frontend/backend layout, development, deployment), contributing
  guide, code of conduct, security/support policies, issue & PR templates,
  CODEOWNERS, Dependabot (npm + Maven), `.editorconfig`, `.gitattributes`.

### Existing live product (for context)

- Multi-tenant workspaces with Admin/Manager/Member RBAC, projects and
  issues (comments, labels, attachments, audit history), JWT auth with
  refresh-token rotation, WebSocket live board updates, Redis cache with
  in-memory fallback, and a transactional email outbox.
- Stack: Java 21 Spring Boot app + Java 8 rules + Java 11 notify modules
  (`backend/`), React 19 + TypeScript + Vite (`frontend/`), Neon Postgres,
  Upstash Redis; Vercel + Render free tiers, no card.
