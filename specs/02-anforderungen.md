# Lodestar 02: Anforderungen und Akzeptanzkriterien

Status: Entwurf · 12.12.2026 · Format wie `sdlc-plattform/specs` (Gegeben/Wenn/Dann, „Kritisch“)

## Anforderungen

- **A-1 Meldung.** Eine Meldung hat Titel, Problembeschreibung (Pflicht), betroffene Nutzergruppe, optional Anhang (max. 10 MB, Virenscan über Aegis-Konvention) und Quelle (`formular`, `api`, `email`, `phoenix`, `tidemark`). Die Meldung ist sofort für die meldende Person sichtbar.
- **A-2 Idee und Belege.** Eine Idee bündelt eine oder mehrere Meldungen. Jede Meldung ist genau einer Idee zugeordnet oder offen. Die Zahl der Meldungen und betroffenen Personen ist an der Idee sichtbar.
- **A-3 Dublettenvorschlag.** Beim Anlegen sucht Lodestar ähnliche Ideen (Vektorsuche über Titel und Beschreibung, Embeddings über das Gateway `/llm/v1`) und zeigt bis zu fünf Kandidaten mit Ähnlichkeitswert. Zusammenführen ist eine menschliche Aktion.
- **A-4 Bewertung.** Je Portfolio ist ein Verfahren eingestellt: RICE (Reach, Impact 0,25–3, Confidence 50–100 %, Effort in Personenwochen) oder WSJF (Business Value, Time Criticality, Risk Reduction, Job Size; Fibonacci). Die Bewertung speichert Werte, Bewertende und Zeitpunkt; Änderungen sind versioniert.
- **A-5 Erwarteter Nutzen.** Jede zur Entscheidung vorgelegte Idee nennt eine messbare Erwartung (Kennzahl, Ausgangswert, Zielwert). Tidemark liest diese Angabe nach dem Release.
- **A-6 Gate G0.** Nur die Rolle Portfolioverantwortung entscheidet `ACCEPTED`, `DEFERRED` (mit Wiedervorlagedatum) oder `REJECTED`. Jede Entscheidung braucht eine Begründung (mind. 20 Zeichen). Wer bewertet hat, darf allein entscheiden, aber die Entscheidung zeigt beide Personen.
- **A-7 Übergabe an SpecLab.** Bei `ACCEPTED` sendet Lodestar `idea.accepted` über eine Outbox (`sdlc-contracts/java-outbox`). SpecLab legt daraus einen Anforderungsentwurf mit `idea_ref` an und bestätigt mit `sdlc-receipt/v1`. Erst nach `accepted`-Receipt steht die Idee auf „an SpecLab übergeben“.
- **A-8 Rückmeldung.** Meldende sehen den Status ihrer Meldung und den Grund bei Absage. Optional E-Mail bei Statuswechsel (abschaltbar je Person).
- **A-9 Folgeideen aus Phoenix.** `incident.closed` mit Feld `follow_up_ideas[]` erzeugt je Eintrag eine Meldung mit Quelle `phoenix` und Link auf den Incident. Doppelt zugestellte Ereignisse erzeugen keine doppelten Meldungen (Idempotenz über `event_id`).
- **A-10 Status aus SpecLab.** Lodestar zeigt für angenommene Ideen den aktuellen Spec-Status (lesend über Ereignisse `spec.approved` bzw. SpecLab-API), damit Meldende sehen, wie weit ihre Idee ist.
- **A-11 Datenschutz.** Meldungen externer Personen speichern nur Name und E-Mail, die nach 12 Monaten ohne Aktivität gelöscht werden. Exporte an das Gateway enthalten keine personenbezogenen Daten (Datenklasse `intern`).
- **A-12 Audit.** Jede Statusänderung, Bewertung und Zusammenführung landet im Audit-Log mit Hash-Kette (Muster aus SpecLab).

## Akzeptanzkriterien

### AK-1
- **Gegeben** eine Idee mit Status `PRIORITIZED`
- **Wenn** eine Person ohne Rolle Portfolioverantwortung sie annehmen will
- **Dann** antwortet Lodestar mit 403, und der Status bleibt unverändert
- **Kritisch** ja

### AK-2
- **Gegeben** eine angenommene Idee
- **Wenn** SpecLab die Übergabe mit `accepted` bestätigt
- **Dann** liegt in SpecLab genau ein Anforderungsentwurf mit `idea_ref`, und in company-mcp liegt genau ein `idea.accepted`
- **Kritisch** ja

### AK-3
- **Gegeben** SpecLab ist nicht erreichbar
- **Wenn** eine Idee angenommen wird
- **Dann** bleibt das Ereignis in der Outbox, wird mit Backoff erneut gesendet, und die Idee zeigt „Übergabe ausstehend“

### AK-4
- **Gegeben** eine neue Meldung mit fast gleichem Text wie eine bestehende Idee
- **Wenn** sie angelegt wird
- **Dann** steht die bestehende Idee unter den Dublettenkandidaten, und nichts wird automatisch zusammengeführt

### AK-5
- **Gegeben** ein `incident.closed` mit zwei Folgeideen, zweimal zugestellt
- **Wenn** Lodestar es verarbeitet
- **Dann** existieren genau zwei Meldungen mit Quelle `phoenix`

### AK-6
- **Gegeben** eine Ablehnung ohne Begründung
- **Wenn** sie gespeichert werden soll
- **Dann** lehnt Lodestar ab und nennt das Pflichtfeld

### AK-7
- **Gegeben** ein Portfolio mit Verfahren RICE und Werten Reach 300, Impact 2, Confidence 80 %, Effort 4
- **Wenn** die Bewertung gespeichert wird
- **Dann** zeigt Lodestar den Wert 120 und speichert alle Eingaben mit Bewertenden
