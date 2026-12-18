# Lodestar 03: Schnittstellen und Ereignisse

Status: Entwurf · 12.12.2026

## REST-API (Auszug)

Alle Endpunkte unter `/api/v1`, Anmeldung über Portcullis (OIDC für Menschen, Client Credentials für Dienste).

| Methode und Pfad | Zweck | Rolle / App-Rolle |
|---|---|---|
| `POST /submissions` | Meldung anlegen | angemeldet; Dienst: `idea.submit` |
| `GET /submissions/mine` | Eigene Meldungen | angemeldet |
| `GET /ideas?status=&portfolio=` | Ideen suchen | PO, Portfolio, Auditor |
| `POST /ideas` | offene Meldungen zu einer Idee bündeln | PO |
| `POST /ideas/{id}/merge` | Meldungen oder Ideen zusammenführen | PO |
| `GET /ideas/{id}/duplicates` | Dublettenkandidaten | PO |
| `PUT /ideas/{id}/score` | Bewertung setzen | PO |
| `POST /ideas/{id}/decision` | G0: `ACCEPTED`/`DEFERRED`/`REJECTED` + Begründung | Portfolioverantwortung |
| `GET /ideas/{id}/audit` | Audit-Verlauf | Auditor |
| `GET /actuator/health`, `/actuator/prometheus` | Betrieb (Sentinel) | intern |

Implementierter API-Ausschnitt: `backend/src/main/resources/openapi/lodestar.yaml`. Die Datei deckt nur die lokal verfügbaren Endpunkte ab; Dubletten, Merge und Ereignisempfang folgen später.

## Ereignisse

### Produziert

| Typ | Wann | Payload (Entwurf) |
|---|---|---|
| `idea.accepted` | G0 = `ACCEPTED` | `idea_ref`, `title`, `problem`, `target_group`, `expected_outcome {metric, baseline, target}`, `score {method, value, inputs}`, `submission_count`, `decided_by`, `decision_reason`, `links[]` |
| `idea.rejected` | G0 = `REJECTED` | `idea_ref`, `decided_by`, `decision_reason` |

`spec_ref` fehlt bei beiden, weil noch keine Spec existiert. Die Korrelation läuft über `idea_ref`; SpecLab übernimmt `idea_ref` in die Spec-Metadaten und in `spec.approved`.

### Konsumiert

| Typ | Von | Wirkung |
|---|---|---|
| `incident.closed` | Phoenix | Folgeideen werden Meldungen (A-9) |
| `spec.approved` | SpecLab | Status-Anzeige an der Idee (A-10), Zuordnung über `idea_ref` |

Zustellung an Lodestar nach der Zustellregel (`sdlc-kette.md` Abschnitt 6.1): Beide Ereignisse sind Beobachtungen. Lodestar holt sie im Minutentakt über den Ereignis-Feed von company-mcp ab (`GET /api/v1/events?types=incident.closed,spec.approved&after=<cursor>`, App-Rolle `events.read`) und speichert den Cursor. Idempotenz über `event_id` in `inbox_event`.

## Verträge

| Vertrag | Rolle |
|---|---|
| `sdlc-event/v1` | Umschlag aller Ereignisse |
| `sdlc-receipt/v1` | Empfang von SpecLab; eigene Bestätigung für `incident.closed` |
| Neu: Payload-Schemas `idea-accepted`, `idea-rejected` | zuerst in `sdlc-contracts/schemas/payloads/` mit Fixtures |

## Änderungen bei Nachbarn

- **SpecLab:** Empfangsendpunkt für `idea.accepted` (Anforderungsentwurf, Status `DRAFT`, Feld `idea_ref`), `idea_ref` im Export `factory-spec/v1` als optionales Metadatum (additiv).
- **Phoenix:** Feld `follow_up_ideas[]` im Payload von `incident.closed`.
- **Portcullis:** App-Rolle `idea.submit`; Gruppen-Abbildung für Portfolioverantwortung.
- **Sentinel:** SLO-Datei `slo/lodestar.yaml`, Dashboard, Runbook.
