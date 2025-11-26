 SUMO + TraCI Java Demo

Description
- Small demo project controlling SUMO via TraCI from Java. Prints vehicle IDs and basic info; includes simple traffic light queries.

Requirements
- SUMO installed (`sumo`, `sumo-gui` available in PATH).
- Java 17+ (JDK).
- Libraries:
  - `lib/` contains required jars (e.g., `traas-1.1.jar`).
  - Optional: `libtraci/` contains Java sources for TraCI (if you compile them yourself).

Project layout (relative to `/Users/andrepacholak/Uni/Java`)
- `src/Main.java` — entry point.
- `src/*.java` — vehicle and traffic light managers.
- `sumo/sumo.sumocfg` — SUMO configuration file.
- `sumo/net.net.xml`, `sumo/nodes.nod.xml`, `sumo/edges.edg.xml`, `sumo/routes.rou.xml` — network and routes.
- `lib/` — jars.
- Optional: `libtraci/` — TraCI Java sources.

Run SUMO (GUI)
- From project root:
  - Linux/macOS (PATH): `sumo-gui -c sumo/sumo.sumocfg`
  - macOS (Homebrew path): `/opt/homebrew/bin/sumo-gui -c sumo/sumo.sumocfg`
  - Windows (if SUMO is in PATH): `sumo-gui -c sumo\sumo.sumocfg`
  - Windows (full path example): `"C:\Program Files (x86)\Eclipse\Sumo\bin\sumo-gui.exe" -c sumo\sumo.sumocfg`

Run SUMO (headless)
- Linux/macOS (PATH): `sumo -c sumo/sumo.sumocfg`
- macOS (Homebrew path): `/opt/homebrew/bin/sumo -c sumo/sumo.sumocfg`
- Windows (PATH): `sumo -c sumo\sumo.sumocfg`
- Windows (full path example): `"C:\Program Files (x86)\Eclipse\Sumo\bin\sumo.exe" -c sumo\sumo.sumocfg`

Build and Run the Java app


## Build and Run the Java app

**Windows (PowerShell)**
1. Compile libtraci and src:
  javac -d bin (Get-ChildItem -Path libtraci -Filter "*.java" -Recurse).FullName; javac -cp bin -d bin src\*.java
2. Run:
  java -cp bin Main

**macOS / Linux**
1. Compile:
  javac -cp "lib/*" src/*.java 
2. Run:
  java -cp "src:lib/*" Main