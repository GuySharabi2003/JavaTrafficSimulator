# Test-Ordner für SUMO + TraCI

Kurzbeschreibung
- Kleines Demo-Projekt, das SUMO via TraCI ansteuert und Fahrzeug-IDs ausliest.

Voraussetzungen
- SUMO installiert (`sumo`, `sumo-gui`).
- Java 8+.
- Benötigte JARs liegen in: `lib/` (z. B. `lib/traas-1.1.jar`). Optional: `libtraci/` enthält Java-Quellen/Packages.

Wichtige Dateien (relative Pfade ab dem Ordner `/Users/andrepacholak/Uni/Java`)
- `src/Main.java` — Beispielprogramm (Entry-Point).
- `sumo/sumo.sumocfg` — SUMO-Konfigurationsdatei.
- `sumo/net.net.xml`, `sumo/nodes.nod.xml`, `sumo/edges.edg.xml`, `sumo/routes.rou.xml` — Netz- und Routendaten.
- `lib/` — benötigte Bibliotheken (z. B. `traas-1.1.jar`).
- Optional: `libtraci/` — zusätzliche TraCI-Implementierung/Quellen.

SUMO starten — GUI
- Aus dem Projekt-Root starten:
  - sumo-gui -c sumo/sumo.sumocfg
- Alternativ ins `sumo/`-Verzeichnis wechseln:
  - cd sumo
  - sumo-gui -c sumo.sumocfg
- Falls SUMO nicht im PATH (macOS Homebrew Beispiel):
  - /opt/homebrew/bin/sumo-gui -c sumo/sumo.sumocfg

SUMO starten — Headless (ohne GUI)
- sumo -c sumo/sumo.sumocfg
- Falls SUMO nicht im PATH:
  - /opt/homebrew/bin/sumo -c sumo/sumo.sumocfg

## Kompilieren & Ausführen

**Windows (PowerShell)**
1. Kompiliere libtraci und src:
  javac -d bin (Get-ChildItem -Path libtraci -Filter "*.java" -Recurse).FullName; javac -cp bin -d bin src\*.java
2. Starten:
  java -cp bin Main

**macOS / Linux**
1. Kompilieren:
  javac -cp "lib/*" src/*.java 
2. Starten:
  java -cp "src:lib/*" Main