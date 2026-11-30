# Hackathon Template

Spring Boot Kotlin backend + Next.js frontend monorepo. MongoDB persistence.

Read `.agents/context/product.md` and `.agents/context/domain-model.md` before implementing any feature.

## Quick Start

**Whole stack** (MongoDB + backend + frontend in Docker, from the repo root):
```bash
docker compose up --build   # frontend http://localhost:3000, backend http://localhost:8080
```

**Backend** (MongoDB in Docker, app from the IDE or Gradle, profile `local`):
```bash
docker compose up -d mongodb
cd backend && SPRING_PROFILES_ACTIVE=local MONGODB_URI=mongodb://localhost:27017/db ./gradlew bootRun   # MONGODB_URI is required
```

**Frontend** (from `frontend/`):
```bash
npm install
npm run dev        # http://localhost:3000
npm run check      # typecheck, lint, format check, tests - run after every change
npm run api:gen    # regenerate the API client from openapi.json
```

**API contract** (from the repo root, needs Docker):
```bash
./scripts/api-sync.sh   # openapi.json from the backend + regenerated client; CI fails when they drift
```

**Tests:**
```bash
cd backend && ./gradlew test integrationTest   # Spock unit + integration specs (Docker for Testcontainers)
cd frontend/apps/web && npm run test           # Vitest
```

## Skills

See `.agents/skills/` for specialized guidance:
- `kotlin-springboot` - Spring Boot + Kotlin best practices (MongoDB)
- `api-contract` - Keep backend, `openapi.json` and the generated client in sync; resolve their merge conflicts
- `vercel-react-best-practices` - React/Next.js performance
- `web-design-guidelines` - UI review against Web Interface Guidelines (accessibility, UX)
- `ponytail` - Minimal, pragmatic development
- `git-commit` - Conventional commits

## Context

See `.agents/context/`:
- `product.md` - Challenge, demo scenario, invariants, edge cases (filled in at the event)
- `glossary.md` - Domain terms, one canonical name per concept (filled in at the event)
- `domain-model.md` - Domains, aggregates, lifecycles, relationships (filled in at the event)
- `domain/` - Raw challenge materials dropped in by the team (brief, judging criteria, sample data, partner docs); source of truth for the files above
- `backend/backend-architecture.md` - Backend stack and hexagonal feature-first structure: `@ApiController` with `/api/{version}` prefix, Spock + Testcontainers + ArchUnit testing
- `backend/decisions/` - Backend ADRs, one file each: MongoDB persistence, persistence adapters, exception handling, hexagonal architecture
- `frontend/frontend-architecture.md` - Frontend stack and structure
- `frontend/decisions/` - Frontend ADRs, one file each

## Definition of done

A task (GitHub issue) is done when:
- every acceptance criterion is covered by passing tests: Spock unit and integration specs (backend), Vitest tests (frontend);
- names match `.agents/context/glossary.md` in Kotlin, TypeScript, API paths and UI copy;
- `./scripts/api-sync.sh` was re-run and `lib/api/` committed if the contract changed;
- `./gradlew check` and `npm run check` pass;
- the behavior was verified in the running app, and the PR says `Closes #<issue>`.

## Rules

See `.agents/rules/`:
- `general.md` - Rules for every task: code quality, security, workflow
- `backend.md` - Backend rules: MongoDB, logging, DTOs, errors, API contract, Spock tests
- `frontend.md` - Frontend rules: quality gate, API client, data fetching, UI library, accessibility
