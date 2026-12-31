# Lodestar – Ideen, Bedarf und Priorisierung

> **Name:** Leitstern der Seefahrer: zeigt, was als Nächstes gebaut wird. (Arbeitstitel bis 12.12.2026: Radar)

> Status: **M1 teilweise umgesetzt** · Phase 0 der SDLC-Kette · Intake, Ideenbündelung, RICE, G0, Audit-Hash-Kette, retryfähiger Event-Versand und idempotenter SpecLab-Empfänger lokal implementiert · Envelope- und Payload-Schemas werden in den Consumer-CIs gegen versionierte Snapshots geprüft; Payload-Verträge bleiben vorläufig · produktive Zustellung noch nicht konfiguriert · Entscheidung: `sdlc-plattform/adr/ADR-005-phasenprojekte.md`

> Einstieg: [Introduction](INTRODUCTION.md) · [Architekturübersicht](docs/overview.svg) · [Schnittstellen & Ereignisse](specs/03-schnittstellen-und-ereignisse.md) · [Architektur & Plan](specs/04-architektur-und-plan.md)

**Lokaler API-Testzugang:** Im `dev`-Profil ist der Basic-Auth-Benutzer
standardmaessig `local`; `LODESTAR_DEV_PASSWORD` muss lokal gesetzt werden und
hat bewusst keinen Default. Lodestar ist ein API-Dienst, keine Login-UI.
Synthetische Ereignisse und Vertragsbeispiele liegen in den Backend-
Integrationstests und den versionierten Vertrags-Fixtures; keine Login-Aufnahme, dafür ein [API-Ablauf als Bild](#so-sieht-es-aus).
Weitere Hinweise: [Lokale Testdaten](docs/local-demo.md).

## In einfachen Worten

Lodestar ist der Briefkasten und die Waage am Anfang der Kette. Hier landen Ideen, Wünsche, Beschwerden und Folgeideen aus Incidents. Lodestar fasst Doppeltes zusammen, macht den Nutzen vergleichbar und gibt die angenommenen Ideen als Anforderung an SpecLab weiter. Was Lodestar nicht annimmt, bekommt eine begründete Absage.

**Beispiel:** Drei Kundinnen melden über das Formular, dass sie Bestellungen nicht stornieren können. Ein Incident ergibt dasselbe Thema als Folgeidee. Lodestar bündelt alles zu `IDEA-42` und zeigt 3 Meldungen, 1 Incident und einen RICE-Wert von 18. Die Portfolioverantwortliche nimmt die Idee an. SpecLab bekommt per `idea.accepted` einen Anforderungsentwurf mit allen Belegen.

## So sieht es aus

Lodestar hat noch keine Oberfläche. Das Bild zeigt echte Aufrufe an die lokale API mit erfundenen Daten.

![Lodestar-API: Idee einreichen, bündeln, bewerten, entscheiden und Rückmeldung abrufen](docs/screenshots/api-ablauf.png)

**Was du siehst:** Eine Meldung wird zur Idee gebündelt und mit RICE bewertet (Wert 120). Eine Annahme mit zu kurzer Begründung lehnt Gate G0 ab. Danach sieht die einreichende Person Status und Begründung. `handoff_status: PENDING` heißt: Die Übergabe an SpecLab ist vorgemerkt, aber nicht zugestellt.

## Warum es Lodestar braucht

Bis zum 12.12.2026 deckte Pontix (Feedback & Backlog) diese Phase teilweise ab. Seit Pontix entfernt ist (ADR-002), gibt es keinen Eingang für Rückmeldungen mehr. Anforderungen tauchen in SpecLab ohne Herkunft auf, und es gibt keine nachvollziehbare Antwort darauf, warum eine Idee umgesetzt wurde und eine andere nicht.

## Was Lodestar macht und was nicht

| Macht | Macht nicht |
|---|---|
| Ideen aus Formular, E-Mail-Weiterleitung, API, Phoenix (Folgeideen) und Tidemark (Auffälligkeiten) annehmen | Specs schreiben (SpecLab) |
| Dubletten per Ähnlichkeitssuche vorschlagen und Meldungen bündeln | Aufgaben planen (ACTOR) |
| Bewerten mit RICE oder WSJF, Verfahren je Portfolio wählbar | Roadmap-Software, Gantt, Ressourcenplanung |
| Gate G0: Annehmen, Zurückstellen, Ablehnen mit Begründung | Personenbewertung oder Abstimmungen mit Wirkung auf Gehälter |
| Rückmeldung an die Meldenden (Status, Absage-Grund) | Kundensupport-Ticketsystem |

## Stellung in der Kette

```
Meldende, Phoenix, Tidemark ──► Lodestar ──idea.accepted──► SpecLab ──► Keystone ──► ACTOR …
```

- **Eingang:** Formular und API (Portcullis-Login), `incident.closed` mit Folgeideen (Phoenix), Kennzahl-Auffälligkeiten (Tidemark, manuell übernommen)
- **Ausgang:** `idea.accepted` und `idea.rejected` (`sdlc-event/v1`) an SpecLab und company-mcp
- **Nutzt:** company-mcp `/llm/v1` (Zusammenfassung, Dublettenvorschlag), Portcullis (Anmeldung, Dienst-Token)

## Specs

| Datei | Inhalt |
|---|---|
| [specs/01-vision-und-abgrenzung.md](specs/01-vision-und-abgrenzung.md) | Problem, Nutzer, Ziel, Abgrenzung, Recherche |
| [specs/02-anforderungen.md](specs/02-anforderungen.md) | Anforderungen und Akzeptanzkriterien |
| [specs/03-schnittstellen-und-ereignisse.md](specs/03-schnittstellen-und-ereignisse.md) | APIs, Ereignisse, Verträge |
| [specs/04-architektur-und-plan.md](specs/04-architektur-und-plan.md) | Architektur, Datenmodell, Meilensteine, Risiken |

Übergreifend gilt [`sdlc-plattform/docs/sdlc-kette.md`](../sdlc-plattform/docs/sdlc-kette.md).

## Geplanter Stack

Spring Boot 4.2 (Modulith), Java 25, React 19, PostgreSQL 17 mit `pgvector` für die Ähnlichkeitssuche. Damit gleich wie SpecLab und company-brain (ADR-004).

## Dokumentation

- [Introduction](INTRODUCTION.md) - Orientierung für Produkt und Mitwirkende
- [Architekturübersicht](docs/overview.svg) - Intake, Entscheidung, Outbox und SpecLab-Übergabe
- [Schnittstellen und Ereignisse](specs/03-schnittstellen-und-ereignisse.md)
- [Architektur und Plan](specs/04-architektur-und-plan.md)

## Stand

### Lokaler Intake-Slice

- `POST /api/v1/submissions`: speichert Titel, Problem, Zielgruppe und Quelle; Einreichende werden ausschließlich aus der authentisierten Identität übernommen.
- `GET /api/v1/submissions/mine`: gibt nur eigene Meldungen zurück. Gehört eine Meldung zu einer Idee, stehen unter `idea` deren Status, die Begründung der letzten Entscheidung und bei Zurückstellung das Datum der Wiedervorlage. Wer entschieden hat, wird nicht genannt.
- `POST /api/v1/ideas`: bündelt eine oder mehrere offene Meldungen zu einer Idee im Portfolio. Aktuell ist das Bootstrap-Portfolio `default` mit RICE angelegt.
- `GET /api/v1/ideas?status=&portfolio=`: Liste mit optionalen Filtern, maximal 100 Ideen.
- `PUT /api/v1/ideas/{id}/score`: validiert und versioniert RICE-Werte; die Beispielwerte 300, 2, 80 %, 4 ergeben 120. Angenommene und abgelehnte Ideen lassen sich nicht neu bewerten, zurückgestellte schon.
- `POST /api/v1/ideas/{id}/decision`: Gate G0 mit Pflichtbegründung (mindestens 20 Zeichen), eigener Portfoliorolle und Pflicht-Wiedervorlagedatum bei Zurückstellung. Für eine Annahme braucht die Idee außerdem Kennzahl, Ausgangs- und Zielwert (`expected_metric`, `expected_baseline`, `expected_target`).
- `GET /api/v1/ideas/{id}`: Status der Idee einschließlich Übergabestatus. Erst ein gültiges `accepted`-/`duplicate`-Receipt setzt `handoff_status=DELIVERED`.
- `GET /api/v1/ideas/{id}/audit`: nur für Auditoren; prüft die globale SHA-256-Hash-Kette vor der Ausgabe.
- `GET /api/v1/outbox/dead-letters`: letzte 100 fehlgeschlagenen Zustellungen, nur für Auditoren; Event-Payloads werden nicht offengelegt.
- Annahme und Ablehnung schreiben ein `sdlc-event/v1`-Ereignis atomar in die Outbox. Der aktivierbare Worker sendet mit Bearer-Token, leased fällige Einträge konkurrenzsicher, wiederholt Netzwerkfehler/429/5xx mit exponentiellem Backoff bis 5 Minuten und dead-lettert ungültige Receipts sowie permanente 4xx.
- Der Worker ist standardmäßig deaktiviert. Für den Versand `LODESTAR_HANDOFF_ENABLED=true`, `LODESTAR_HANDOFF_URL` (vollständige Empfänger-URL) und `LODESTAR_HANDOFF_TOKEN` setzen; `LODESTAR_INSTANCE_ID` benennt die Quelle. Die konfigurierte Ziel-URL muss ein `{"receipt": ...}`-Receipt nach `sdlc-receipt/v1` liefern.
- `LODESTAR_HANDOFF_URL` muss aus der Lodestar-Laufzeit erreichbar sein und den vollständigen Pfad `/api/integrations/lodestar/events` enthalten. `LODESTAR_HANDOFF_TOKEN` ist als Secret zu setzen: projektgebundener SpecLab-API-Token mit Scope `idea:import`; seine erstellende Persona muss im gewählten Projekt die Rolle `PO` haben. Das Secret nicht in Compose-Dateien, Git oder Logs schreiben.
- **SpecLab-Empfänger:** `POST /api/integrations/lodestar/events` nimmt `idea.accepted` und `idea.rejected` an. `idea.accepted` erzeugt transaktional ein projektgebundenes Work Item samt DRAFT-Spec; `idea.rejected` wird quittiert, ohne ein Work Item anzulegen. Wiederholungen sind über `event_id` idempotent, eine `idea_ref` kann nur einmal importiert werden. Der Token braucht `idea:import`, ein Projekt und dort eine PO-Rolle.
- **Verträge und CI:** Das Envelope-Schema `sdlc-event/v1`, vorläufige Payload-Schemas und Fixtures liegen in `sdlc-contracts/schemas/` und `fixtures/events/valid/`. Lodestar und SpecLab prüfen versionierte Kopien aus `contracts/lodestar/` in je einem CI-Job; Änderungen am Quellvertrag müssen bewusst in beide Snapshots übernommen werden. Die Snapshots belegen Umschlag und Payload-Form, aber keine produktive Zustellung.
- **Integrationsgrenze:** SpecLab-Integrationstests prüfen Annahme, Duplikat, Konflikt, Ablehnung und fehlenden Scope; Lodestar prüft die tatsächlichen Outbox-Payload-Schlüssel. Eine produktive Ende-zu-Ende-Zustellung ist noch nicht nachgewiesen; URL und projektgebundener Token müssen in der Laufzeit konfiguriert werden. Zielpfad: `/api/integrations/lodestar/events`.
- API und Dienstzugriff erfordern `idea.submit`. Produktiv werden Authorities aus dem OIDC-Claim `roles` gelesen; bis Portcullis bereitsteht, existiert ein Basic-Auth-Konto ausschließlich im `dev`-Profil. `LODESTAR_DEV_PASSWORD` ist Pflicht und hat keinen Default.
- PostgreSQL-/Flyway-Schema, Docker Compose, Testcontainers-Integrationstests und GitHub Actions CI sind angelegt. `mvn -B verify` prüft 16 PostgreSQL-Integrationstests, 6 Receipt- und HTTP-Transporttests und 6 Vertragstests.
- **Fachregeln als Verträge:** RICE-Bewertung ([`ScoringContract`](backend/src/main/java/de/sdlc/lodestar/scoring/ScoringContract.java)) und Gate G0 ([`DecisionContract`](backend/src/main/java/de/sdlc/lodestar/decision/DecisionContract.java)) sind mit [Rulewright](backend/libs/README.md) als benannte Regeln beschrieben. Die Vertragstests rufen die echten Services mit vielen erzeugten Eingaben gegen PostgreSQL auf und legen Berichte in `backend/target/contracts` ab. Die lesbare, freigegebene Fassung liegt in `backend/src/test/contracts`; eine gewollte Regeländerung gibt ein Mensch mit `mvn test -Drulewright.approve=true` frei. Im Betrieb wird nichts davon geprüft.

Eigenständiger Komplettstart (PostgreSQL + Backend, Ports an `127.0.0.1` gebunden):

```bash
cp .env.example .env             # LODESTAR_DB_PASSWORD und LODESTAR_DEV_PASSWORD setzen
docker compose up -d --build
```

Compose verwendet standardmäßig das Profil `standalone` (inklusive lokalem `dev`-Login); die Event-Übergabe bleibt aus.
Für eine explizite SpecLab-Integration `LODESTAR_SPRING_PROFILES=integrated`,
`LODESTAR_HANDOFF_URL` und den projektgebundenen `LODESTAR_HANDOFF_TOKEN`
setzen. Der Dev-Login ist nicht für Produktion gedacht; produktive VPS-Konfiguration mit Auto-HTTPS siehe [`sdlc-plattform/deploy/vps/README.md`](../sdlc-plattform/deploy/vps/README.md). Für den gemeinsamen
SDLC-Stack setzt die Workspace-Compose-Datei den internen Empfängerpfad.

**Noch offen:** normative Freigabe der vorläufigen `idea.accepted`/`idea.rejected`-Payload-Verträge, automatische Synchronisierung der CI-Snapshots, Live-Ende-zu-Ende-Abnahme mit erreichbarer SpecLab-URL und Secret, WSJF und Portfolio-Konfiguration, Dubletten und Zusammenführen, React-Oberfläche, Dateiupload mit Virenscan und produktive Portcullis-Integration. Die OIDC-Gruppenabbildung muss mit Portcullis abgestimmt werden.

## Mitwirken und Sicherheit

- **`main` ist geschützt.** Nur der Inhaber `Arnold1307` kann dort pushen oder Pull Requests mergen. Force-Push und Löschen von `main` sind für alle gesperrt.
- **Änderungen von anderen** laufen über einen eigenen Branch oder Fork und einen Pull Request. Zuständig für das Review ist laut [CODEOWNERS](.github/CODEOWNERS) der Inhaber.
- **Keine Geheimnisse ins Repo.** `.env`-Dateien und private Schlüssel sind per `.gitignore` ausgeschlossen; Secret Scanning mit Push Protection ist eingeschaltet.
- **Sicherheitslücken** bitte vertraulich melden: [SECURITY.md](SECURITY.md).

## Engineering-Leitfaden und Agenten

- [Engineering- und Spezifikationsleitfaden](docs/engineering-guide.md)
- [Agent-Anweisungen](AGENTS.md)
- [Skills](.agents/skills/) und [Agents](.agents/agents/)
