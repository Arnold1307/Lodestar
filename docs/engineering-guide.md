# Lodestar: Engineering- und Spezifikationsleitfaden

## Zweck und aktueller Stand

Lodestar erfasst Ideen, Bedarf und Priorisierung als vorgelagerte Stufe der SDLC-Kette. Die [README](../README.md) und [Introduction](../INTRODUCTION.md) unterscheiden ausdrücklich den geplanten Gesamtumfang vom derzeitigen lokalen Intake-Slice. Dokumentiere nur den tatsächlich implementierten Teil als verfügbar.

## Repository-Karte

- [`specs/`](../specs/) enthält Vision, Anforderungen, Schnittstellen/Ereignisse sowie Architektur und Plan.
- [`backend/`](../backend/) enthält den Java/Spring-Boot-Service.
- [`contracts/`](../contracts/) enthält Lodestar-Verträge, Schemas und Fixtures.
- [`docs/`](./) enthält Orientierung und [lokalen API-Testzugang](local-demo.md).
- [`.github/workflows/`](../.github/workflows/) enthält die Repository-Automation.

Die Verträge sind wichtige Grenzen zwischen dem Intake-Service und nachgelagerten SDLC-Komponenten. Änderungen sollten nicht stillschweigend Verantwortlichkeiten in anderen Projekten übernehmen.

## Änderungs- und Prüfablauf

1. Vor einer fachlichen Änderung die Vision, Anforderung, betroffenen Event-/API-Vertrag und Architektur-Spec lesen.
2. Vor einer Backend-Änderung den zugehörigen Vertrag unter `contracts/` und die verwendeten Fixtures prüfen.
3. Implementierungsstatus in README und Introduction nur ändern, wenn der Code den Claim tatsächlich trägt.
4. Lokale API-Zugangsdaten aus [local-demo.md](local-demo.md) nur für die lokale Entwicklung verwenden; keine Geheimnisse committen.
5. Build- und Testbefehle der [README](../README.md) verwenden. Vertrag, Backend und Dokumentation gemeinsam validieren, wenn die Änderung alle betrifft.

## Dokumentationspflege

Specs beschreiben Ziel und Grenzen; Quellcode, Tests und Verträge belegen den aktuellen Stand. Bei Widersprüchen den Konflikt dokumentieren und klären, nicht durch einen unkommentierten README-Claim verdecken. Links und `git diff --check` vor Abschluss prüfen.

## Git-Historie und Pull Requests

Für freigegebene Historienbereinigungen gilt die lokale
[Checkliste](../.agents/skills/git-historienbereinigung/SKILL.md): Zugangsdaten zuerst
sperren oder rotieren, Referenzen und Sicherungen prüfen und GitHub-PR-Refs gesondert behandeln.
