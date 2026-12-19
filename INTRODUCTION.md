# Introduction

Lodestar ist die Intake- und Priorisierungsphase am Anfang der SDLC-Kette. Es
sammelt Ideen und Rückmeldungen, bündelt Einreichungen, dokumentiert RICE-
Bewertungen und unterstützt eine begründete Portfolioentscheidung an Gate G0.

## Where it fits

Eine angenommene Idee wird in derselben Transaktion wie die Entscheidung in
Lodestars PostgreSQL-Outbox geschrieben. Ist das Relay konfiguriert, sendet es
`idea.accepted` an SpecLab. SpecLab legt daraus ein projektgebundenes Work Item
und einen Spec-Entwurf an. Abgelehnte Ideen werden quittiert, ohne ein Work
Item anzulegen. Der [Architekturüberblick](docs/overview.svg) zeigt den Ablauf.

## Start here

- Das [README](README.md) beschreibt verfügbare Endpunkte, Setup,
  Konfiguration, Tests und aktuelle Einschränkungen.
- Vor Änderungen an Ereignisformaten oder Zustellung die
  [Schnittstellen- und Ereignisspezifikation](specs/03-schnittstellen-und-ereignisse.md)
  lesen.
- Vor Änderungen an Modul- oder Persistenzgrenzen
  [Architektur und Plan](specs/04-architektur-und-plan.md) lesen.

Der Handoff-Worker ist standardmäßig deaktiviert. Für eine Live-Zustellung
braucht es einen erreichbaren SpecLab-Endpunkt und einen projektgebundenen
API-Token mit `idea:import`; die erstellende Persona muss im Projekt die
PO-Rolle haben. Das Token gehört in den Secret-Store der Laufzeit, nie in die
Versionsverwaltung.

## Current scope

Der lokale Implementierungsstand umfasst Submission-Intake, Ideenbündelung,
RICE-Bewertung, Gate-G0-Entscheidungen, eine Hash-Kette für Audit-Einträge,
eine retryfähige Event-Outbox und den idempotenten SpecLab-Empfänger.
Web-Oberfläche, WSJF- und Portfolio-Konfiguration, Dublettenprüfung und
-zusammenführung sowie produktive Identitätsintegration bleiben offen. Die
Payload-Schemas sind vorläufig; Consumer-CIs prüfen versionierte Snapshots.

## Local test access

Lodestar has no interactive UI. The optional `dev` profile exposes a Basic-auth
API identity named `local`; set `LODESTAR_DEV_PASSWORD` yourself (it has no
default). Synthetic event cases are exercised by backend integration tests;
see [local test data](docs/local-demo.md).

## Engineering-Leitfaden und Agenten

- [Engineering- und Spezifikationsleitfaden](docs/engineering-guide.md)
- [Agent-Anweisungen](AGENTS.md)
- [Skills](.agents/skills/) und [Agents](.agents/agents/)
