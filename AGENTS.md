# Agent instructions

Start with [the engineering guide](docs/engineering-guide.md), then read [README](README.md), [Introduction](INTRODUCTION.md), and the relevant files in `specs/` and `contracts/`.

- Separate the implemented intake slice from the planned Lodestar scope.
- Keep backend behavior, schemas, fixtures, and event/API contracts consistent.
- Treat neighboring SDLC components as independent ownership boundaries.
- Do not publish local passwords, tokens, or claims unsupported by code/tests.
- Use the validation commands documented in README and run `git diff --check`.

Use the [Lodestar documentation skill](.agents/skills/documentation-maintenance/SKILL.md) and [read-only reviewer](.agents/agents/documentation-reviewer.md) for documentation changes.

## Agents and skills for this code

Read the matching file before you start; Claude Code loads them by itself.

| File | Use for |
|---|---|
| [`lodestar-gate-regel`](.claude/skills/lodestar-gate-regel/SKILL.md) | Skill: Fachregel zu Meldung, Idee, Bewertung oder Gate G0 in Lodestar ändern |
| [`lodestar-uebergabe`](.claude/skills/lodestar-uebergabe/SKILL.md) | Skill: Übergabe von Lodestar an SpecLab ändern |
| [`lodestar-gate-reviewer`](.claude/agents/lodestar-gate-reviewer.md) | Agent: Prüft Lodestar-Änderungen auf umgehbare Entscheidungen, verlorene Ereignisse und Datenabfluss an Meldende |
