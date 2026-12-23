# Lodestar 03: Schnittstellen und Ereignisse

Status: Entwurf · 12.12.2026

Projektüberblick: [README](../README.md) · [Introduction](../INTRODUCTION.md) · [Architekturübersicht](../docs/overview.svg)

## REST-API (Auszug)

Alle Endpunkte unter `/api/v1`, Anmeldung über Portcullis (OIDC für Menschen, Client Credentials für Dienste).

| Methode und Pfad | Zweck | Rolle / App-Rolle |
|---|---|---|
| `POST /submissions` | Meldung anlegen | angemeldet; Dienst: `idea.submit` |
| `GET /submissions/mine` | Eigene Meldungen, mit Status und Begründung der zugehörigen Idee (A-8) | angemeldet |
| `GET /ideas?status=&portfolio=` | Ideen suchen | PO, Portfolio, Auditor |
| `POST /ideas` | offene Meldungen zu einer Idee bündeln | PO |
| `POST /ideas/{id}/merge` | Meldungen oder Ideen zusammenführen | PO |
| `GET /ideas/{id}/duplicates` | Dublettenkandidaten | PO |
| `PUT /ideas/{id}/score` | Bewertung setzen | PO |
| `POST /ideas/{id}/decision` | G0: `ACCEPTED`/`DEFERRED`/`REJECTED` + Begründung | Portfolioverantwortung |
| `GET /ideas/{id}` | Idee einschließlich Übergabestatus lesen | PO, Portfolio, Auditor |
| `GET /ideas/{id}/audit` | Audit-Verlauf | Auditor |
| `GET /outbox/dead-letters` | Letzte 100 fehlgeschlagenen Zustellungen, ohne Payload | Auditor |
| `GET /actuator/health`, `/actuator/prometheus` | Betrieb (Sentinel) | intern |

Implementierter API-Ausschnitt: `backend/src/main/resources/openapi/lodestar.yaml`. Die Datei deckt nur die lokal verfügbaren Endpunkte ab; Dubletten, Merge und Ereignisempfang folgen später.

## Ereignisse

### Produziert

| Typ | Wann | Payload (Entwurf) |
|---|---|---|
| `idea.accepted` | G0 = `ACCEPTED` | `idea_ref`, `title`, `problem`, `target_group`, `expected_outcome {metric, baseline, target}`, `score {method, value, inputs}`, `submission_count`, `decided_by`, `decision_reason`, `links[]` |
| `idea.rejected` | G0 = `REJECTED` | `idea_ref`, `decided_by`, `decision_reason` |

`spec_ref` fehlt bei beiden, weil noch keine Spec existiert. Die Korrelation läuft über `idea_ref`; SpecLab übernimmt `idea_ref` in die Spec-Metadaten und in `spec.approved`.

Die Ereignisse werden als `sdlc-event/v1`-Umschlag mit `event_id`, `event_type`, `occurred_at`, W3C-formatierter `trace_id`, `source` und `payload` gespeichert. Der konfigurierte HTTP-Empfänger muss `{"receipt": <sdlc-receipt/v1>}` zurückgeben. Nur ein Receipt mit passender `event_id` und Status `accepted` oder `duplicate` markiert die Übergabe als abgeschlossen. 429, 5xx und Transportfehler werden mit exponentiellem Backoff (2 Sekunden bis maximal 5 Minuten) wiederholt; ungültige Receipts und permanente 4xx landen als sichtbare Dead-Letter.

Der Versandworker ist standardmäßig deaktiviert. Aktivierung erfordert `LODESTAR_HANDOFF_ENABLED=true`, `LODESTAR_HANDOFF_URL` (vollständige, von Lodestar erreichbare URL einschließlich `/api/integrations/lodestar/events`) und `LODESTAR_HANDOFF_TOKEN`. Das Token muss ein projektgebundener SpecLab-API-Token mit `idea:import` sein; die erstellende Persona benötigt im Projekt die Rolle `PO`. Das Token gehört in den Secret-Store der Laufzeit, nicht in Repository oder Compose-Datei. SpecLab stellt `POST /api/integrations/lodestar/events` bereit: `idea.accepted` erzeugt idempotent ein projektgebundenes Work Item mit DRAFT-Spec; `idea.rejected` wird ohne Work Item quittiert. Lokale Integrationstests belegen Sender und Empfänger, eine produktive Ende-zu-Ende-Abnahme erfordert noch die Laufzeitkonfiguration.

Das Umschlag-Schema `sdlc-event/v1`, die vorläufigen Payload-Schemas und Fixtures liegen in `sdlc-contracts`. Lodestar und SpecLab validieren in ihren CI-Workflows versionierte Snapshots unter `contracts/lodestar/`, weil das Quell-Repository privat ist. Änderungen am Quellvertrag müssen zusammen mit beiden Snapshots und deren Commit-Pin aktualisiert werden. Die Snapshot-Prüfung validiert vollständigen Umschlag und Payload, nicht den HTTP-Laufzeitpfad.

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
| Vorläufige Payload-Schemas `idea-accepted`, `idea-rejected` | `sdlc-contracts/schemas/payloads/` mit Fixtures; Consumer-CI prüft versionierte Snapshots |

## Änderungen bei Nachbarn

- **SpecLab:** Empfangsendpunkt für `idea.accepted` und `idea.rejected`; die `idea_ref`-Zuordnung wird im Inbox-Ledger gespeichert und als Requirement-Quelle angezeigt. `idea_ref` im Export `factory-spec/v1` bleibt eine additive Folgearbeit.
- **Phoenix:** Feld `follow_up_ideas[]` im Payload von `incident.closed`.
- **Portcullis:** App-Rolle `idea.submit`; Gruppen-Abbildung für Portfolioverantwortung.
- **Sentinel:** SLO-Datei `slo/lodestar.yaml`, Dashboard, Runbook.
