# Radar – Ideen, Bedarf und Priorisierung

> Status: **Entwurf** (Specs zur Freigabe, kein Code) · Phase 0 der SDLC-Kette · Angelegt 12.12.2026 · Entscheidung: `sdlc-plattform/adr/ADR-005-phasenprojekte.md`

## In einfachen Worten

Radar ist der Briefkasten und die Waage am Anfang der Kette. Hier landen Ideen, Wünsche, Beschwerden und Folgeideen aus Incidents. Radar fasst Doppeltes zusammen, macht den Nutzen vergleichbar und gibt die angenommenen Ideen als Anforderung an SpecLab weiter. Was Radar nicht annimmt, bekommt eine begründete Absage.

**Beispiel:** Drei Kundinnen melden über das Formular, dass sie Bestellungen nicht stornieren können. Ein Incident ergibt dasselbe Thema als Folgeidee. Radar bündelt alles zu `IDEA-42` und zeigt 3 Meldungen, 1 Incident und einen RICE-Wert von 18. Die Portfolioverantwortliche nimmt die Idee an. SpecLab bekommt per `idea.accepted` einen Anforderungsentwurf mit allen Belegen.

## Warum es Radar braucht

Bis zum 12.12.2026 deckte Pontix (Feedback & Backlog) diese Phase teilweise ab. Seit Pontix entfernt ist (ADR-002), gibt es keinen Eingang für Rückmeldungen mehr. Anforderungen tauchen in SpecLab ohne Herkunft auf, und es gibt keine nachvollziehbare Antwort darauf, warum eine Idee umgesetzt wurde und eine andere nicht.

## Was Radar macht und was nicht

| Macht | Macht nicht |
|---|---|
| Ideen aus Formular, E-Mail-Weiterleitung, API, Einsatz (Folgeideen) und Pegel (Auffälligkeiten) annehmen | Specs schreiben (SpecLab) |
| Dubletten per Ähnlichkeitssuche vorschlagen und Meldungen bündeln | Aufgaben planen (ACTOR) |
| Bewerten mit RICE oder WSJF, Verfahren je Portfolio wählbar | Roadmap-Software, Gantt, Ressourcenplanung |
| Gate G0: Annehmen, Zurückstellen, Ablehnen mit Begründung | Personenbewertung oder Abstimmungen mit Wirkung auf Gehälter |
| Rückmeldung an die Meldenden (Status, Absage-Grund) | Kundensupport-Ticketsystem |

## Stellung in der Kette

```
Meldende, Einsatz, Pegel ──► Radar ──idea.accepted──► SpecLab ──► Bauplan ──► ACTOR …
```

- **Eingang:** Formular und API (Pforte-Login), `incident.closed` mit Folgeideen (Einsatz), Kennzahl-Auffälligkeiten (Pegel, manuell übernommen)
- **Ausgang:** `idea.accepted` und `idea.rejected` (`sdlc-event/v1`) an SpecLab und company-mcp
- **Nutzt:** company-mcp `/llm/v1` (Zusammenfassung, Dublettenvorschlag), Pforte (Anmeldung, Dienst-Token)

## Specs

| Datei | Inhalt |
|---|---|
| [specs/01-vision-und-abgrenzung.md](specs/01-vision-und-abgrenzung.md) | Problem, Nutzer, Ziel, Abgrenzung, Recherche |
| [specs/02-anforderungen.md](specs/02-anforderungen.md) | Anforderungen und Akzeptanzkriterien |
| [specs/03-schnittstellen-und-ereignisse.md](specs/03-schnittstellen-und-ereignisse.md) | APIs, Ereignisse, Verträge |
| [specs/04-architektur-und-plan.md](specs/04-architektur-und-plan.md) | Architektur, Datenmodell, Meilensteine, Risiken |

Übergreifend gilt [`sdlc-plattform/docs/sdlc-kette.md`](../sdlc-plattform/docs/sdlc-kette.md).

## Geplanter Stack

Spring Boot 4.1 (Modulith), Java 25, React 19, PostgreSQL 17 mit `pgvector` für die Ähnlichkeitssuche. Damit gleich wie SpecLab und company-brain (ADR-004).

## Stand

Nur Specs. Kein Code, kein Remote, kein CI. Offene Entscheidung: Abschnitt 7.3 der Projektübersicht revidieren (siehe ADR-005).
