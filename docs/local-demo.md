# Lodestar: lokaler API-Testzugang

Architektur, Spezifikationsquellen und Entwicklungsregeln: [Engineering-Leitfaden](engineering-guide.md).

Lodestar hat keine interaktive Benutzeroberfläche. Im optionalen `dev`-Profil
ist der Basic-Auth-Benutzer standardmäßig `local`. Setze
`LODESTAR_DEV_PASSWORD` selbst; die Anwendung startet im Dev-Profil ohne
gesetztes Passwort nicht. Das Passwort gehört in die lokale Umgebung, nicht
in versionierte Dateien.

Synthetische Ereignisfälle werden durch die Backend-Integrationstests geprüft.
Versionierte Envelope- und Payload-Fixtures liegen in den Vertrags-Snapshots
und `sdlc-contracts`; sie belegen keine Live-Zustellung.

Die README enthält die lokalen Startbefehle. Es gibt keinen Browser-Login. Einen
vollständigen Ablauf über die API zeigt [dieses Bild](screenshots/api-ablauf.png).
