# SUMO + Libtraci Java Demo

## Description

- Small demo project controlling SUMO via TraCI from Java (console app).
- Prints vehicle IDs and basic info; includes simple traffic light queries.
- Uses **libtraci + libtracijni** (official SUMO Java bindings).  
  TraaS / TraCI4J are **not used anymore**, as they are deprecated in the SUMO docs.
- Additional helper:
  - `RandomVehicles` generates extra vehicles and writes `SumoConfig/routes.rou.gen.xml`.

## Tech Stack

- **Language / Runtime**
  - Java 17 (console application, no GUI framework yet)
- **Simulator**
  - SUMO (Simulation of Urban MObility)
  - Custom network and routes in [`SumoConfig/`](SumoConfig):
    - [`net.net.xml`](SumoConfig/net.net.xml)
    - [`nodes.nod.xml`](SumoConfig/nodes.nod.xml)
    - [`edges.edg.xml`](SumoConfig/edges.edg.xml)
    - [`routes.rou.xml`](SumoConfig/routes.rou.xml)
    - generated: [`routes.rou.gen.xml`](SumoConfig/routes.rou.gen.xml)
    - [`sumo.sumocfg`](SumoConfig/sumo.sumocfg)
- **TraCI / Java bindings**
  - `libs/libtraci-1.25.0.jar` (Java bindings, referenced in [`pom.xml`](pom.xml))
  - native `libtracijni` from SUMO:
    - macOS: [`lib/libtracijni.jnilib`](lib/libtracijni.jnilib)
    - other OS: use the native lib from your local SUMO installation (`$SUMO_HOME/bin`)
- **Build / Tooling**
  - Maven:
    - `mvn clean compile`
    - `mvn exec:java`
  - Optional tools:
    - [`scripts/java_to_mermaid.py`](scripts/java_to_mermaid.py) for auto-generating UML in [`UmlDiagram/classUML_auto.mmd`](UmlDiagram/classUML_auto.mmd)
  - Editor:
    - Visual Studio Code (Java extensions, Maven support)

## Project Layout

- Root:
  - [`pom.xml`](pom.xml) – Maven configuration, includes libtraci JAR
  - [`README.md`](README.md) – this file
  - [`.gitignore`](.gitignore)
- Java sources:
  - [`src/main/java/Main.java`](src/main/java/Main.java) – entry point, starts SUMO via libtraci and runs the simulation loop
  - [`src/main/java/RandomVehicles.java`](src/main/java/RandomVehicles.java) – generates random vehicles and writes `routes.rou.gen.xml`
  - [`src/main/java/SimVehicle.java`](src/main/java/SimVehicle.java) – wrapper for vehicle data
  - [`src/main/java/VehicleManager.java`](src/main/java/VehicleManager.java) – high-level API for accessing vehicle information (internally uses `org.eclipse.sumo.libtraci.Vehicle`)
  - [`src/main/java/TrafficLightManager.java`](src/main/java/TrafficLightManager.java) – high-level API for traffic lights (`org.eclipse.sumo.libtraci.TrafficLight`)
  - [`src/main/java/de/...`](src/main/java/de) / [`src/main/java/it/...`](src/main/java/it) – libtraci-related packages (if needed)
- Native / libraries:
  - [`lib/libtracijni.jnilib`](lib/libtracijni.jnilib) – native libtraci JNI for macOS
  - [`libs/libtraci-1.25.0.jar`](libs/libtraci-1.25.0.jar) – Java libtraci JAR
- SUMO configuration:
  - [`SumoConfig`](SumoConfig) – net, routes and SUMO configuration files
- Documentation / tools:
  - [`doc/`](doc) – project documentation
  - [`UmlDiagram/classUML_auto.mmd`](UmlDiagram/classUML_auto.mmd) – auto-generated class diagram (Mermaid)
  - [`scripts/java_to_mermaid.py`](scripts/java_to_mermaid.py) – script to generate Mermaid UML

## Requirements

- **Java**
  - JDK 17 or newer
- **SUMO**
  - SUMO installed and available:
    - `sumo` and/or `sumo-gui` in `PATH`, or
    - explicit binary path set via environment variable `SUMO_BINARY`
  - `$SUMO_HOME` set (recommended)
- **Libtraci / libtracijni**
  - Java bindings: `libs/libtraci-1.25.0.jar` (already in repo, referenced in [`pom.xml`](pom.xml))
  - Native library (`libtracijni`):
    - macOS: included as [`lib/libtracijni.jnilib`](lib/libtracijni.jnilib)
    - Linux / Windows: use the version from your SUMO installation (e.g. `$SUMO_HOME/bin/libtracijni.so` / `.dll`)
  - Make sure the JVM can load `libtracijni`:
    - either via `System.loadLibrary("tracijni")` and proper `java.library.path`
    - or (current code) by loading the file directly from `lib/libtracijni.jnilib` in [`Main`](src/main/java/Main.java)

## OS-specific notes

`Main` selects the SUMO binary depending on the OS:

- Windows:  
  `C:\Program Files (x86)\Eclipse\Sumo\bin\sumo-gui.exe`
- macOS (Homebrew default):  
  `/opt/homebrew/bin/sumo-gui`
- Linux:  
  `sumo-gui` (via `PATH`)

You can override this by setting the environment variable `SUMO_BINARY`:

- macOS / Linux:

  ```sh
  export SUMO_BINARY=/full/path/to/sumo-gui
  mvn exec:java
  ```

- Windows (PowerShell):

  ```
  [System.Environment]::SetEnvironmentVariable("SUMO_BINARY","C:\Users\User\Downloads\sumo-win64-1.25.0\sumo-1.25.0\bin\sumo-gui.exe","User")
  
  powershell
  $env:SUMO_BINARY = "C:\Path\to\sumo-gui.exe"
  mvn exec:java
  ```

## Build and Run

### 1. Build

From the project root:

```sh
mvn clean compile
```

This:

- compiles all Java sources in [`src/main/java`](src/main/java)
- adds `libs/libtraci-1.25.0.jar` to the classpath (see [`pom.xml`](pom.xml))

### 2. Run the Java app

```sh
mvn exec:java
```

Behavior:

1. `Main` loads the native `libtracijni` (currently from [`lib/libtracijni.jnilib`](lib/libtracijni.jnilib)).
2. `RandomVehicles.randomVehicles(100)` creates random vehicles and writes [`SumoConfig/routes.rou.gen.xml`](SumoConfig/routes.rou.gen.xml).
3. `Simulation.start(...)` starts SUMO via libtraci with `SumoConfig/sumo.sumocfg`.
4. The simulation loop:
   - steps the simulation (`Simulation.step()`),
   - reads vehicle IDs and properties via [`VehicleManager`](src/main/java/VehicleManager.java) / [`SimVehicle`](src/main/java/SimVehicle.java),
   - reads traffic lights via [`TrafficLightManager`](src/main/java/TrafficLightManager.java),
   - prints basic information to the console,
   - optionally could modify speeds (hook at `t == 10`).

## Logging

- Dependencies: SLF4J (`slf4j-api`) and Logback (`logback-classic`) were added to `pom.xml` so the project uses the SLF4J API with Logback as the runtime binding.
- Configuration: the Logback configuration file is located at `src/main/resources/logback.xml`. It configures a rolling file appender that writes to `logs/app.log` and a console appender. The package `sim` is set to `DEBUG`, the root logger to `INFO`.
- Source changes: `Main.java` and `RandomVehicles.java` (and other classes) now use `org.slf4j.Logger`/`LoggerFactory` and log via `log.info`, `log.debug`, `log.warn` and `log.error` instead of `System.out`/`System.err`.
- Log directory: a `logs/` directory was created at the project root; the default logfile path is `logs/app.log`. You can change the path or levels by editing `src/main/resources/logback.xml`.
- Viewing logs: follow the file while the app runs (`tail -f logs/app.log` on Unix; `Get-Content logs\app.log -Wait` on PowerShell).

### Log analyzer
Under scripts a small loganalyzer application, programmed in python can be found. To run it a virtualenv is recommended, to create and activate one run:
```powershell
virtualenv .venv
.venv\Scripts\activate
```

To start the application change into the scripts folder, and from there the easyest way is to execute run_log_analyzer.py: `py run_log_analyzer.py`.

Alternatevly if `streamlit` is already installed, run `streamlit run log_analyzer.py`


## SUMO: GUI and headless

You can also run SUMO manually (for debugging):

### Run SUMO with GUI

From the project root:

- Linux/macOS (if `sumo-gui` in `PATH`):

  ```sh
  sumo-gui -c SumoConfig/sumo.sumocfg
  ```

- macOS (Homebrew default path):

  ```sh
  /opt/homebrew/bin/sumo-gui -c SumoConfig/sumo.sumocfg
  ```

- Windows (if SUMO in `PATH`):

  ```cmd
  sumo-gui -c SumoConfig\sumo.sumocfg
  ```

- Windows (full path example):

  ```cmd
  "C:\Program Files (x86)\Eclipse\Sumo\bin\sumo-gui.exe" -c SumoConfig\sumo.sumocfg
  ```

### Run SUMO headless

- Linux/macOS (PATH):

  ```sh
  sumo -c SumoConfig/sumo.sumocfg
  ```

- macOS (Homebrew path):

  ```sh
  /opt/homebrew/bin/sumo -c SumoConfig/sumo.sumocfg
  ```

- Windows (PATH):

  ```cmd
  sumo -c SumoConfig\sumo.sumocfg
  ```

## Development Notes

- **RandomVehicles**
  - [`RandomVehicles`](src/main/java/RandomVehicles.java) reads all `<route>` IDs from [`SumoConfig/routes.rou.xml`](SumoConfig/routes.rou.xml),
  - generates a configurable number of `<vehicle>` elements with random routes and departure times,
  - writes them together with a default `<vType>` into [`SumoConfig/routes.rou.gen.xml`](SumoConfig/routes.rou.gen.xml).
- **Generated files**
  - `routes.rou.gen.xml` is generated; it can be excluded from version control if desired (see [`.gitignore`](.gitignore)).
- **UML / Docs**
  - Use `scripts/java_to_mermaid.py` to regenerate [`UmlDiagram/classUML_auto.mmd`](UmlDiagram/classUML_auto.mmd) if the Java structure changes.
- **IDE**
  - VS Code project settings in [`src/.vscode/settings.json`](src/.vscode/settings.json) are optional and can be adapted per developer.

---

If you change paths (e.g. SUMO binary location or libtracijni location), adjust:

- environment variables (`SUMO_BINARY`, `SUMO_HOME`, etc.)
- or the relevant constants in [`Main`](src/main/java/Main.java).