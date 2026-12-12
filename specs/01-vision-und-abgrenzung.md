# Lodestar 01: Vision und Abgrenzung

Status: Entwurf · 12.12.2026

## Problem

1. **Kein Eingang.** Nach der Entfernung von Pontix gibt es keinen Ort, an dem Nutzer, Fachbereich oder Betrieb Ideen und Probleme melden können. Rückmeldungen gehen per Chat und E-Mail verloren.
2. **Keine Herkunft.** Eine Anforderung in SpecLab sagt nicht, wer sie gewünscht hat, wie viele betroffen sind und welche Belege es gibt. Tidemark kann den Nutzen einer Änderung deshalb nicht auf den ursprünglichen Bedarf zurückführen.
3. **Keine nachvollziehbare Priorität.** Ob eine Idee umgesetzt wird, entscheidet heute, wer zuerst in SpecLab anlegt. Abgelehnte Ideen bekommen keine Antwort.
4. **Rückkanal endet im Leeren.** WS-10 schickt Lehren aus Incidents an Regeln, Lerneinheiten und Specs, aber nicht dorthin, wo neue Arbeit entsteht.

## Ziel

Jede umgesetzte Anforderung lässt sich auf eine angenommene Idee mit Belegen und einer begründeten Entscheidung zurückführen. Jede Meldung bekommt eine Antwort.

## Nutzer und Rollen

| Rolle (Spec 20-rollen) | Tut in Lodestar |
|---|---|
| Meldende (alle Angemeldeten, optional extern über Formular-Link) | Idee oder Problem melden, Status verfolgen, eigene Meldung ergänzen |
| Produktverantwortung (PO) | Sichten, bündeln, bewerten, zur Entscheidung vorschlagen |
| Portfolioverantwortung | Gate G0: annehmen, zurückstellen, ablehnen |
| Phoenix (Dienst) | Folgeideen aus Nachbetrachtungen einreichen |
| Auditor | Entscheidungen lesen |

## Statusmodell

Kanonisch nach Spec 20-rollen, Bereich Portfolio:

`PROPOSED → TRIAGED → PRIORITIZED → ACCEPTED (= FUNDED) / DEFERRED / REJECTED`, zusätzlich `MERGED` für in einer anderen Idee aufgegangene Meldungen.

## Abgrenzung zu Nachbarn

| Nachbar | Grenze |
|---|---|
| SpecLab | Lodestar beschreibt das **Problem** und den Bedarf. SpecLab beschreibt die **Lösung** mit Kriterien. Ab `idea.accepted` gehört die Arbeit SpecLab; Lodestar zeigt nur noch den Status aus SpecLab an (lesend). |
| ACTOR | Lodestar plant keine Arbeit und kennt keine Aufgaben. |
| Phoenix | Phoenix liefert Folgeideen; die Entscheidung über Umsetzung fällt in Lodestar. Dringende Korrekturen (Hotfix) gehen nicht über Lodestar, sondern direkt als Maßnahme an ACTOR. |
| Tidemark | Tidemark misst Wirkung nach dem Release. Lodestar hält den erwarteten Nutzen fest, damit Tidemark später Soll und Ist vergleichen kann. |
| company-brain | Lodestar speichert keine Fachdoku. Links auf Wissen sind erlaubt. |
| ai-learning | ai-learning hat eigene „Themenwünsche“ (`/api/wuensche`) für Lerninhalte. Die bleiben dort; Lodestar nimmt nur Wünsche an Produkten und an der Kette selbst an. |

## Recherche: Was es gibt und was wir übernehmen

| Ansatz / Werkzeug | Erkenntnis | Übernahme |
|---|---|---|
| Jira Product Discovery, Aha! Ideas, Productboard | Ideen-Eingang getrennt vom Backlog; das Produktteam entscheidet, was befördert wird. Felder für Belege („Insights“) an der Idee. | Trennung Eingang ↔ Entscheidung, Belege als eigene Objekte |
| RICE (Intercom) | (Reach × Impact × Confidence) ÷ Effort; gut bei unsicherem Nutzen | Standardverfahren |
| WSJF (SAFe) | Cost of Delay ÷ Job Size; gut, wenn der Zeitpunkt zählt | Wahlweise je Portfolio |
| Atlassian Handbook | Bewertung mit Zahlen plus qualitativer Begründung; Zahlen allein entscheiden nicht | Pflicht-Begründung bei G0 |
| Opportunity Solution Tree (T. Torres) | Ergebnis → Chancen → Lösungen trennen | Optionales Feld „angestrebtes Ergebnis“, keine Baumgrafik in M1 |
| Fider, Canny (Feedback-Portale) | Öffentliche Abstimmung führt zu Lautstärke-Priorität | Stimmen zählen als „Reach“-Hinweis, nicht als Entscheidung |

Quellen: [Atlassian – Prioritization](https://www.atlassian.com/software/jira/product-discovery/resources/handbook/prioritization), [Aha! – Prioritize ideas](https://www.aha.io/roadmapping/guide/idea-management/how-do-i-prioritize-product-ideas), [Centercode – RICE](https://www.centercode.com/blog/rice-framework-how-to-prioritize-product-features-and-beta-feedback).

## Nicht-Ziele

- Keine Roadmap-, Portfolio- oder Budgetplanung (bleibt 7.3 der Übersicht bis auf den Eingang).
- Kein Support-Ticketsystem und keine SLA-Verwaltung für Kundenanfragen.
- Keine automatische Annahme: Die KI schlägt Dubletten und Zusammenfassungen vor, entscheidet aber nie.
