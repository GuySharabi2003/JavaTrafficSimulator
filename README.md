# SUMO + TraCI Java Demo

## Description
- Small demo project controlling SUMO via TraCI from Java. Prints vehicle IDs and basic info; includes simple traffic light queries.
- We **migrated our project to libtracijni / libtraci** (official SUMO Java bindings), since TraaS and TraCI4J are no longer maintained and the SUMO documentation recommends using the official bindings instead.

## Techstack

- Java 17+ as the programming language (console application, no GUI framework yet).
- SUMO as the simulator with custom network and route configuration in the `SumoConfig/` folder:
  - `*.net.xml`
  - `*.nod.xml`
  - `*.edg.xml`
  - `routes.rou.xml`
  - `sumo.sumocfg`
- ~~TraaS as the Java TraCI client using:~~
- Libtraci Java bindings from SUMO (`libtraci-*.jar` + `libtracijni` native lib), accessed via:
  - `de.dlr.sumo.*` / `de.tudresden.sumo.*` (depending on version)
- Custom wrapper/manager classes:
  - `Main` – entry point
  - `Vehicle`
  - `VehicleManager`
  - `TrafficLightManager`
  - `RandomVehicles`
- Build and run via **Maven** using:
  - `mvn clean compile`
  - `mvn exec:java -Dexec.mainClass=Main`
- Frontend:
  - `Figma.com`for the Frontend-Design

- Debugging:
  - `vscode debugger` to run code step by step
  - `look up in the documentation` better understand the used resources
  - `LLM's` Helping to understand errors:
    
    prompts

    ```md
    Hilf mir den folgenden Fehler zu verstehen und schlage mir behebungs strategien vor.
    ### error
    <the Java error>
    ```

## Timeplan-Milestone1:


| Feature / Task                                   | Description                                                                                  | Estimated Time | Milestone   |
|--------------------------------------------------|----------------------------------------------------------------------------------------------|----------------|------------|
| Project setup & folder structure                 | Set up Git repository, folder structure (src, lib, libtraci, sumo, doc), .gitignore, README | 2–3 h          | Milestone 1 |
| SUMO basic setup                                 | Create SUMO network and routes in `SumoConfig/`, configure demo simulation                         | 5–6 h          | Milestone 1 |
| TraCI connection (Main.java)                     | Connect to SUMO, start/stop simulation, implement a simple simulation loop                   | 4–5 h          | Milestone 1 |
| Wrapper classes: Vehicle / VehicleManager        | Implement classes, read vehicle IDs, provide basic operations (e.g., position)               | 7–8 h          | Milestone 1 |
| Wrapper classes: TrafficLightManager             | Read TLS IDs, get/set current phase                                                          | 4–5 h          | Milestone 1 |
| RandomVehicles generator                         | Implement `RandomVehicles.java`, generate additional vehicles and route file                 | 3–4 h          | Milestone 1 |
| Class diagram & documentation (`CLASS_DIAGRAM.md`)| Create UML diagram (classUML.\*) and short description of main classes                      | 3–4 h          | Milestone 1 |
| GUI mockup (`Gui-Mockup.pdf`)                    | Create Figma/Draw.io mockup for the future JavaFX GUI                                        | 6–7 h          | Milestone 1 |
| Milestone 1 report                               | Write project overview, tech stack, time plan, and team roles                               | 3–4 h          | Milestone 1 |


## Requirements
- SUMO installed (`sumo`, `sumo-gui` available in PATH).
- Java 17+ (JDK).
- Libraries:
  - ~~`lib/` contains required jars (e.g., `traas-1.1.jar`).~~
  - `libtraci-<version>.jar` from the SUMO installation installed into the local Maven repository.
  - Native `libtracijni` available in `$SUMO_HOME/bin` (configured via `java.library.path`).

## Project layout
*`Disclaimer`*:  An AI tool provided initial suggestions and assistance for the project structure.

- `src/main/java/Main.java` — entry point.
- `src/main/java/*.java` — vehicle and traffic light managers.
- `SumoConfig/sumo.sumocfg` — SUMO configuration file.
- `SumoConfig/net.net.xml`, `SumoConfig/nodes.nod.xml`, `SumoConfig/edges.edg.xml`, `SumoConfig/routes.rou.xml` — network and routes.
- Optional: `lib/` — additional jars (not needed for libtraci).

## Run SUMO (GUI)
- From project root:
  - Linux/macOS (PATH): `sumo-gui -c SumoConfig/sumo.sumocfg`
  - macOS (Homebrew path): `/opt/homebrew/bin/sumo-gui -c SumoConfig/sumo.sumocfg`
  - Windows (if SUMO is in PATH): `sumo-gui -c sumo\sumo.sumocfg`
  - Windows (full path example): `"C:\Program Files (x86)\Eclipse\Sumo\bin\sumo-gui.exe" -c sumo\sumo.sumocfg`

## Run SUMO (headless)
- Linux/macOS (PATH): `sumo -c SumoConfig/sumo.sumocfg`
- macOS (Homebrew path): `/opt/homebrew/bin/sumo -c SumoConfig/sumo.sumocfg`
- Windows (PATH): `sumo -c sumo\sumo.sumocfg`
- Windows (full path example): `"C:\Program Files (x86)\Eclipse\Sumo\bin\sumo.exe" -c sumo\sumo.sumocfg`


# Build and Run the Java app

## All platforms (Maven)
1. Compile:
   `mvn clean compile`
2. Run:
   `mvn exec:java -Dexec.mainClass=Main`