# Lodestar – Ideen, Bedarf und Priorisierung

> **Name:** Leitstern der Seefahrer: zeigt, was als Nächstes gebaut wird. (Arbeitstitel bis 12.12.2026: Radar)

> Status: **M1 teilweise umgesetzt** · Phase 0 der SDLC-Kette · Intake, Ideenbündelung, RICE, G0, Audit-Hash-Kette und persistente Outbox lokal implementiert; Zustellung an SpecLab noch offen · nicht committet/gepusht · Entscheidung: `sdlc-plattform/adr/ADR-005-phasenprojekte.md`

## In einfachen Worten

Lodestar ist der Briefkasten und die Waage am Anfang der Kette. Hier landen Ideen, Wünsche, Beschwerden und Folgeideen aus Incidents. Lodestar fasst Doppeltes zusammen, macht den Nutzen vergleichbar und gibt die angenommenen Ideen als Anforderung an SpecLab weiter. Was Lodestar nicht annimmt, bekommt eine begründete Absage.

**Beispiel:** Drei Kundinnen melden über das Formular, dass sie Bestellungen nicht stornieren können. Ein Incident ergibt dasselbe Thema als Folgeidee. Lodestar bündelt alles zu `IDEA-42` und zeigt 3 Meldungen, 1 Incident und einen RICE-Wert von 18. Die Portfolioverantwortliche nimmt die Idee an. SpecLab bekommt per `idea.accepted` einen Anforderungsentwurf mit allen Belegen.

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

## Stand

### Lokaler Intake-Slice

- `POST /api/v1/submissions`: speichert Titel, Problem, Zielgruppe und Quelle; Einreichende werden ausschließlich aus der authentisierten Identität übernommen.
- `GET /api/v1/submissions/mine`: gibt nur eigene Meldungen zurück.
- `POST /api/v1/ideas`: bündelt eine oder mehrere offene Meldungen zu einer Idee im Portfolio. Aktuell ist das Bootstrap-Portfolio `default` mit RICE angelegt.
- `GET /api/v1/ideas?status=&portfolio=`: Liste mit optionalen Filtern, maximal 100 Ideen.
- `PUT /api/v1/ideas/{id}/score`: validiert und versioniert RICE-Werte; die Beispielwerte 300, 2, 80 %, 4 ergeben 120.
- `POST /api/v1/ideas/{id}/decision`: Gate G0 mit Pflichtbegründung (mindestens 20 Zeichen), eigener Portfoliorolle und Pflicht-Wiedervorlagedatum bei Zurückstellung.
- `GET /api/v1/ideas/{id}/audit`: nur für Auditoren; prüft die globale SHA-256-Hash-Kette vor der Ausgabe.
- Annahme und Ablehnung schreiben ihr Ereignis atomar in eine persistente Outbox. Solange SpecLab-Empfänger und Retry-Worker fehlen, bleibt die Übergabe `PENDING`.
- API und Dienstzugriff erfordern `idea.submit`. Produktiv werden Authorities aus dem OIDC-Claim `roles` gelesen; bis Portcullis bereitsteht, existiert ein Basic-Auth-Konto ausschließlich im `dev`-Profil. `LODESTAR_DEV_PASSWORD` ist Pflicht und hat keinen Default.
- PostgreSQL-/Flyway-Schema, Docker Compose, Testcontainers-Integrationstests und GitHub Actions CI sind angelegt. Die Integrationstests decken 10 Fälle ab.

Lokaler Start: `docker compose up -d postgres`, danach im Verzeichnis `backend` `mvn -B verify`. Für den App-Start `SPRING_PROFILES_ACTIVE=dev`, `LODESTAR_DB_URL=jdbc:postgresql://localhost:5434/lodestar`, `LODESTAR_DB_USER=lodestar`, `LODESTAR_DB_PASSWORD`, `LODESTAR_DEV_USERNAME` und ein eigenes `LODESTAR_DEV_PASSWORD` setzen und `mvn spring-boot:run` ausführen. Der Dev-Login ist nicht für Produktion gedacht.

**Noch offen:** WSJF und Portfolio-Konfiguration, Dubletten und Zusammenführen, vollständige Outbox-Zustellung mit Backoff und SpecLab-Receipt, `idea.accepted`/`idea.rejected`-Verträge in `sdlc-contracts`, React-Oberfläche, Dateiupload mit Virenscan und produktive Portcullis-Integration. Die OIDC-Gruppenabbildung muss mit Portcullis abgestimmt werden.
