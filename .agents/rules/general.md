# General Rules

Apply to every task, backend and frontend. Backend rules: `.agents/rules/backend.md`. Frontend rules: `.agents/rules/frontend.md`.

## Code Quality

- **FOLLOW PATTERNS:** Use existing patterns from the codebase (package structure, dependency injection, error handling).
- **MINIMAL CHANGES:** Apply ponytail principle - smallest change that solves the problem. No over-engineering.
- **MINIMAL COMMENTS:** Code is the source of truth; make it self-explanatory through naming and structure. Write a comment only when the code cannot say why (a non-obvious constraint, a workaround, a disabled lint rule, a type assertion), and keep it to one short line. No comments that restate the code, no multi-line explanations, no KDoc, Javadoc, GroovyDoc or JSDoc blocks. Keep existing comments.
- **TYPE SAFETY:** Use Kotlin null-safety and TypeScript strict mode. No `!!`, `@Suppress`, `eslint-disable` or `as` without a justification comment.

## Testing

- **TEST EVERY FEATURE:** Every new feature and every behavior change ships with tests in the same PR - no tests, not done. Backend: Spock unit specs and integration specs (`.agents/rules/backend.md`). Frontend: Vitest tests (`.agents/rules/frontend.md`).
- **BUGS FIRST FAIL:** For a bug fix, first write a test that reproduces the bug and fails, then fix it.
- **COVER THE EDGES:** Test the happy path, every error path, and the edge cases (empty, missing, boundary values, duplicates), not only the demo scenario.

## Security

- **NO SECRETS:** Never hardcode API keys, passwords, or credentials. Use environment variables if needed.
- **NO DESTRUCTIVE ACTIONS:** Do not delete files, databases, or run destructive commands without explicit user confirmation.
- **NO UNSAFE DEPENDENCIES:** Do not add dependencies with security vulnerabilities or unmaintained packages.

## Workflow

- **READ FIRST:** Always read existing code and context before making changes.
- **DOCUMENT:** Update relevant documentation when changing architecture or adding features.

## Prohibited Actions

- Shipping a feature, behavior change or bug fix without tests
- Hardcoding secrets or credentials
- Deleting data or files without confirmation
- Ignoring existing code patterns
- Bypassing type safety without justification
- Making unnecessary abstractions or over-engineering
