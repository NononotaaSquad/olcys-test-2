<!-- One issue per PR. Title: conventional commit, e.g. `feat(orders): add order list`. -->

Closes #

## What

<!-- What changes, in one or two sentences. -->

## Why

<!-- The problem or demo step this serves (see `.agents/context/product.md`). -->

## How

<!-- Approach and key files; point the reviewer at what to read first. -->

## How to verify

<!-- Steps to see it in the running app (`docker compose up --build`), with screenshots for UI changes. Or: no runtime change. -->

## Reversibility

<!-- Easy to undo? yes/no and how. Flag anything hard to reverse: data model, API contract, shared `packages/ui`. -->

## Checklist

<!-- Tick what you did; delete lines that do not apply (e.g. no backend change). -->

- [ ] Every acceptance criterion is covered: Spock unit + integration specs (backend) / Vitest tests (frontend)
- [ ] `./gradlew check` passes (backend) / `npm run check` passes (frontend)
- [ ] Names match `.agents/context/glossary.md` in Kotlin, TypeScript, API paths and UI copy
- [ ] Contract changed: `./scripts/api-sync.sh` re-run and `frontend/apps/web/lib/api/` committed
- [ ] Verified in the running app; for UI changes, every touched state checked in the browser
- [ ] Scope or architecture changed: `product.md` / `domain-model.md` updated, or a new ADR in `.agents/context/{backend,frontend}/decisions/`
