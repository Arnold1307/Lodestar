# Lodestar 04: Architektur und Umsetzungsplan

Status: Entwurf · 12.12.2026

## Bauen oder einbinden

| Option | Bewertung | Entscheidung |
|---|---|---|
| Jira Product Discovery / Productboard (SaaS) | Ausgereift, aber kein Jira mehr im Zielbild (ADR-002), keine `sdlc-event/v1`-Anbindung, Daten außer Haus | nein |
| Fider (Open Source, Feedback-Portal) | Gutes Abstimmungsportal, aber ohne Bewertung, Gate, Audit und Ereignisse; Go-Stack fremd | nein, Ideen für Oberfläche übernehmen |
| Modul in SpecLab | Spart ein Repo, vermischt aber Problem- und Lösungsraum und Rollen (Portfolio ≠ PO) | nein (siehe Rückfalloption ADR-005) |
| **Eigene schlanke Anwendung** | Gleicher Stack wie SpecLab, Outbox und Audit-Muster wiederverwendbar | **ja** |

## Module (Spring Modulith)

| Modul | Aufgabe |
|---|---|
| `intake` | Meldungen, Anhänge, Quellen, E-Mail-Weiterleitung (M2) |
| `idea` | Ideen, Bündelung, Statusmodell |
| `similarity` | Embeddings über Gateway, `pgvector`-Suche |
| `scoring` | RICE/WSJF, Versionierung |
| `decision` | Gate G0, Begründung, Wiedervorlage |
| `handoff` | Outbox, `idea.accepted`/`rejected`, Receipts |
| `inbox` | Abruf des company-mcp-Ereignis-Feeds für `incident.closed`, `spec.approved` (Cursor, Idempotenz) |
| `audit` | Hash-Kette |
| `identity` | Portcullis-Starter `sdlc-security` |

Architekturtest mit `ApplicationModules.verify()` (wie SpecLab).

## Datenmodell (Kern)

```
portfolio(id, name, scoring_method)
idea(id, idea_ref, portfolio_id, title, problem, target_group, status, expected_metric, baseline, target, created_at)
submission(id, idea_id NULL, source, author_id NULL, external_name NULL, external_email NULL, text, created_at)
score(id, idea_id, method, inputs JSONB, value, scored_by, scored_at, version)
decision(id, idea_id, outcome, reason, decided_by, decided_at, resubmit_on NULL)
idea_embedding(idea_id, embedding vector(1536))
outbox(...) -- aus sdlc-contracts/java-outbox
audit_entry(id, object_ref, action, actor, at, prev_hash, hash)
inbox_event(event_id PK, type, received_at)  -- Idempotenz
```

## Meilensteine

| M | Inhalt | Fertig, wenn |
|---|---|---|
| M0 | Specs freigegeben, Repo, Foundry-Pipeline, Katalogeintrag | Pipeline lokal grün mit leerem Projekt |
| M1 | Meldung, Idee, RICE, G0, Audit, Outbox → SpecLab (gegen lokalen Empfänger) | AK-1, AK-2, AK-3, AK-6, AK-7 grün |
| M2 | Dubletten (Gateway, `pgvector`), Rückmeldung per E-Mail, WSJF | AK-4 grün |
| M3 | Feed-Abruf `incident.closed`/`spec.approved` (braucht company-mcp-Feed), Golden-Path-Schritt 0 | AK-5 grün; Golden Path beginnt bei Lodestar |

## Abhängigkeiten

- `sdlc-contracts`: Payload-Schemas und Fixtures `idea.accepted`, `idea.rejected`.
- SpecLab: Empfangsendpunkt (M1 kann gegen einen Testempfänger laufen).
- Portcullis M1: `sdlc-security`-Starter; bis dahin lokales Login nur im Profil `dev`.
- Phoenix M2 für A-9.

## Risiken

| Risiko | Gegenmaßnahme |
|---|---|
| Lodestar wird zur Roadmap-Software | Nicht-Ziele in 01 sind verbindlich; neue Funktionen nur mit Bezug auf Gate G0 |
| Lautstärke statt Nutzen (viele Meldungen = hohe Priorität) | Meldungszahl ist nur Hinweis für Reach; Begründung bei G0 Pflicht |
| Doppelte Erfassung in SpecLab und Lodestar | SpecLab-Anforderungen ohne `idea_ref` erzeugen in Tidemark den Hinweis „ohne Herkunft“; Übergangsfrist 3 Monate |
| Personenbezogene Daten externer Meldender | A-11: Datensparsamkeit, Löschfrist, kein Versand an das Gateway |
