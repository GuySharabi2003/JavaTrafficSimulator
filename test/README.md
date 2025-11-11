# Test-Ordner für SUMO + TraCI

Kurzbeschreibung
- Kleines Demo-Projekt, das SUMO via TraCI ansteuert und Fahrzeug-IDs ausliest.

Voraussetzungen
- SUMO installiert (kommandozeilen-Binary `sumo` und GUI `sumo-gui`).
- Java 8+.
- Benötigte JARs liegen in: `test/lib/`

Wichtige Dateien (relative Pfade ab dem Ordner `Uni/Java`)
- `test/Main.java` — Beispielprogramm.
- `test/sumo.sumocfg` — SUMO-Konfiguration.
- `test/net.net.xml`, `test/nodes.nod.xml`, `test/edges.edg.xml`, `test/routes.rou.xml` — Netz- und Routendaten.
- `test/lib/` — benötigte Bibliotheken (TraCI JARs).

SUMO starten — GUI
- Aus dem Projekt-Root (`/Users/andrepacholak/Uni/Java`) die GUI mit der Test-Konfiguration starten:
  - sumo-gui -c test/sumo.sumocfg
- Alternativ ins Test-Verzeichnis wechseln und lokal starten:
  - cd test
  - sumo-gui -c sumo.sumocfg
- Falls SUMO nicht im PATH ist, kompletten Pfad verwenden (Beispiel Homebrew auf macOS):
  - /opt/homebrew/bin/sumo-gui -c test/sumo.sumocfg
- Hinweise:
  - Die Option `-c` lädt die angegebene SUMO-Konfigurationsdatei.
  - GUI zum Debugging nutzen; wenn `Main.java` SUMO per TraCI selbst startet, SUMO nicht zusätzlich manuell starten.

SUMO starten — Headless (ohne GUI)
- sumo -c test/sumo.sumocfg
- Falls SUMO nicht im PATH:
  - /opt/homebrew/bin/sumo -c test/sumo.sumocfg

Kompilieren & Ausführen (macOS / Linux) — ausgeführt aus dem Ordner `Uni/Java`
1. Kompilieren:
   javac -cp "test/lib/*:." test/Main.java
2. Starten (wenn `Main` die TraCI-Verbindung herstellt):
   java -cp "test:./test/lib/*" Main

(Hinweis für Windows: `:` in Classpath durch `;` ersetzen.)

Konfiguration
- Pfade zu SUMO oder zur Konfigurationsdatei ggf. in `test/Main.java` anpassen (z. B. `test/sumo.sumocfg` oder absolute Pfade).

Fehler & Debugging
- Prüfen, ob `sumo`/`sumo-gui` ausführbar und im PATH sind.
- Fehlende JARs: Prüfen Sie `test/lib/` auf benötigte TraCI-JARs.
- Bei Verbindungsproblemen: Logs in der Konsole prüfen; ggf. SUMO manuell mit `-v`/`--verbose` starten.

Lizenz / Hinweise
- Achten Sie auf Lizenzen der verwendeten Bibliotheken in `test/lib/`.