---
name: lodestar-uebergabe
description: "Übergabe von Lodestar an SpecLab ändern – Outbox, Zustellung, Quittung, Wiederholung, Ereignis idea.accepted oder idea.rejected, Vertrags-Snapshot."
---

# Übergabe und Vertrag

- Zugestellt ist erst, was der Empfänger mit passender Quittung bestätigt. HTTP 200 allein reicht nicht.
- Wiederholt wird bei Netzfehler, 429 und 5xx. Alles andere geht in die Dead-Letter-Ablage; die Idee zeigt den Fehlschlag.
- Dead-Letter-Ansichten und Logs zeigen keine Nutzdaten.
- Die Dateien unter `contracts/lodestar/` sind ein Snapshot. Ändere den Vertrag in sdlc-contracts und hole ihn dort mit `python tools/sync_event_snapshots.py --write --source-commit <sha>`; das aktualisiert Lodestar und SpecLab gemeinsam.

Prüfen: `python -m pytest contracts/lodestar/test_event_contracts.py -q` und die Tests unter `backend/src/test/java/de/sdlc/lodestar/handoff/`.

Fertig, wenn falsche, fremde und fehlende Quittung sowie ein vorübergehender Fehler getestet sind.
