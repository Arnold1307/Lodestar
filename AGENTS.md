# Agent instructions

Start with [the engineering guide](docs/engineering-guide.md), then read [README](README.md), [Introduction](INTRODUCTION.md), and the relevant files in `specs/` and `contracts/`.

- Separate the implemented intake slice from the planned Lodestar scope.
- Keep backend behavior, schemas, fixtures, and event/API contracts consistent.
- Treat neighboring SDLC components as independent ownership boundaries.
- Do not publish local passwords, tokens, or claims unsupported by code/tests.
- `ScoringContract`, `DecisionContract`, the files in `backend/src/test/contracts` and the tests in `de.sdlc.lodestar.contract` hold the approved business rules. Change them only when the task explicitly asks for it, and never set `rulewright.approve`, use `checkStrength = false`, add to `allowed`, narrow test values or lower `tries` to turn a test green.
- When a contract test fails, follow the counterexample and fix the implementation. If a rule cannot be satisfied, stop and report its id, the counterexample and the reason.
- Use the validation commands documented in README and run `git diff --check`.

Use the [Lodestar documentation skill](.agents/skills/documentation-maintenance/SKILL.md) and [read-only reviewer](.agents/agents/documentation-reviewer.md) for documentation changes.

