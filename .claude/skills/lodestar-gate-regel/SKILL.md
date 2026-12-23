---
name: lodestar-gate-regel
description: "Fachregel zu Meldung, Idee, Bewertung oder Gate G0 in Lodestar ändern – Endpunkt, Status, Rolle, Pflichtfeld, Migration."
---

# Gate- und Ideenregel

1. Anforderung in `specs/02-anforderungen.md` suchen und die AK-Nummer im Test nennen. Fehlt sie, zuerst dort als Entwurf ergänzen.
2. Integrationstest zuerst, nach dem Muster in `backend/src/test/java/de/sdlc/lodestar/intake/SubmissionControllerIntegrationTest.java`: Erfolg, 401, 403 und fachliche Ablehnung ohne Statusänderung.
3. Die handelnde Person kommt aus der Anmeldung, nie aus dem Request.
4. Statusänderungen sperren die Idee (`findByIdForUpdate`). Entscheidung, Audit-Eintrag und Outbox-Ereignis liegen in **einer Transaktion**.
5. Meldende sehen Status und Grund, aber nicht, wer entschieden hat.
6. Schemaänderung als neue Flyway-Datei; bestehende Dateien bleiben unverändert. Werte ablehnen, die die Datenbank still runden würde.
7. `openapi/lodestar.yaml` mitziehen.

Fertig, wenn `mvn -B verify` in `backend/` mit laufendem Docker grün ist.
