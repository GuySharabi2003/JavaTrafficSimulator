# SUMO + Libtraci Java Demo

## Project Overview

This project demonstrates controlling [SUMO](https://www.eclipse.dev/sumo/) (Simulation of Urban MObility) via TraCI from Java. It provides a JavaFX simulation GUI with a dashboard, map view, filters, and PDF/CSV export of statistics. The project uses the official SUMO Java bindings (**libtraci** and **libtracijni**). Deprecated libraries such as TraaS and TraCI4J are not used.

Additional helper scripts are included for generating random vehicles and for automatically creating a UML class diagram from the Java codebase.

## Team
- Scrum Master: André Pacholak
- Backend(TraCI-Integration, Manager-Classes, Simulation-Loop): Daniel Nowotny, André Pacholak
- Frontend-Design(JavaFX-GUI, Figma → JavaFX, Styling): Kai Tobias, Guy Sharabi,André Pacholak
- Testing/Documentation: Guy Sharabi, Kai Tobias, Daniel Nowotny
- Python Helper Modules: Daniel Nowotny



## Milestone 2 Features   


| Feature / Task                                              | Description                                                                                                                                                                                                                                      | Estimated Time | Milestone  2 |
| ----------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | -------------- | ----------- |
| Vehicle snapshot model (SimVehicle)                         | Review and the immutable vehicle snapshot class, including all base attributes (position, speed, IDs) and extended statistics fields (waiting time, emissions, fuel/electricity consumption). Add JavaDoc and small refactorings where needed. | 4–5 h          | Milestone 2 |
| Vehicle statistics & metrics design                         | Define which per-vehicle metrics are relevant for analysis (e.g., average speed, total waiting time, emissions per route/type) and document the formulas and units in a short design document.                                                   | 4–5 h          | Milestone 2 |
| Statistics manager core (StatisticsManager)                 | Extend the statistics manager to compute global KPIs (current time, number of vehicles, average speed) and prepare hooks for further metrics (e.g., total emissions, average delay per vehicle type). Add tests for basic cases.                 | 5–6 h          | Milestone 2 |
| Advanced statistics & reporting                             | Implement additional statistics aggregation (time series buffers, min/max/percentiles) and simple export functions (e.g., CSV or console output for plots in external tools).                                                                    | 5–6 h          | Milestone 2 |
| Traffic light model & manager review                        | Review and refine the traffic light manager and model classes, ensuring that all TLS IDs, phases, and ticks are consistently managed and exposed via a clean API for the controllers and GUI.                                                    | 5–6 h          | Milestone 2 |
| Random TLS controller implementation                        | Finalize and clean up the random traffic light controller: maintain per-TLS phase duration state, respect min/max green time, user locks, and forced phases; add logging for debugging behaviour at junctions.                                   | 6–7 h          | Milestone 2 |
| Adaptive TLS controller logic                               | Implement and fine-tune the adaptive traffic light controller: queue computation per phase, emergency vehicle detection, hysteresis rules, and max-red protection. Add configuration parameters and documentation.                               | 8–10 h         | Milestone 2 |
| TLS controller configuration & switching                    | Add configuration options (e.g., in config file or dialog) to choose between random, round-robin, and adaptive controllers at startup, and allow switching in code via a clean interface.                                                        | 4–5 h          | Milestone 2 |
| JavaFX main window (SimulationGUI)                          | Polish the JavaFX entry point: proper screen sizing, stylesheet loading, lifecycle handling, and wiring of SimulationController and TrafficLightManager. Ensure clean startup/shutdown and error handling.                                       | 7–8 h          | Milestone 2 |
| Simulation frame & panels integration                       | Integrate SimulationFrame, SimulationPanel, and ControlPanel with the controller and view model so that simulation state, traffic lights, and vehicles are drawn and updated correctly.                                                          | 8–10 h         | Milestone 2 |
| ViewModel logic (SimulationViewModel + default)             | Implement or refine the view model logic to expose observable properties for the GUI (status, selected controller, statistics, TLS states) and connect it to the controller and managers.                                                        | 5–6 h          | Milestone 2 |
| Simulation control dialog (SimConfigDialog)                 | Extend the configuration dialog for simulation parameters (time step, controller selection, random seed, statistics toggles) and ensure it writes values back into SimConfig.                                                                    | 6–7 h          | Milestone 2 |
| Route and vehicle generation (RouteManager, RandomVehicles) | Refine route and vehicle generation logic so that test scenarios for different controller strategies can be produced; add parameters for vehicle mix, spawn rates, and route sets.                                                               | 7–9 h          | Milestone 2 |
| Main class integration (Main.java)                          | Integrate controller selection, configuration loading, GUI startup, and simulation loop start/stop logic into the main entry point. Add command-line argument handling if required.                                                              | 5–6 h          | Milestone 2 |
| Documentation & UML update                                  | Update the existing UML class diagram and create an overview diagram of the new managers, controllers, and GUI components. Add a short markdown description of main flows (simulation loop, GUI updates).                                        | 6–8 h          | Milestone 2 |
| Milestone 2 project report                                  | Write a detailed report describing architecture, implemented controllers, GUI features, and evaluation setup (how you will measure performance or compare controllers).                                                                          | 2–3 h          | Milestone 2 |

## Milestone 3 Features

| Feature / Task                                           | Description                                                                                                                                                                                         | Estimated Time | Milestone 3 |
| -------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------- | ----------- |
| Dashboard UI composition                                 | Build the dashboard layout (top/mid/bottom panels) with KPI tiles, charts placeholders, and summary boxes wired to the view model.                                                                  | 12–16 h        | Milestone 3 |
| Sidebar filters (vehicle type, color, speed)             | Implement filter controls in the sidebar, connect them to the statistics manager, and ensure the simulation view updates in real time.                                                             | 10–12 h        | Milestone 3 |
| Export pipeline (CSV/PDF)                                | Add CSV and PDF export actions for dashboard statistics, including filter settings in the exported report.                                                                                        | 10–14 h        | Milestone 3 |
| Statistics export formatter                              | Provide Markdown/CSV formatting helpers for export bundles (headings, sections, lists) with consistent naming.                                                                                      | 6–8 h          | Milestone 3 |
| Vehicle filter panel (map view)                          | Add a reusable filter panel for the map view and integrate it with vehicle drawing/highlighting.                                                                                                   | 8–10 h         | Milestone 3 |
| Edge highlight layer                                     | Implement edge highlighting for selected or filtered entities in the map view, including efficient redraw handling.                                                                               | 8–12 h         | Milestone 3 |
| Dashboard statistics enhancements                        | Extend exportable stats (top edges, lanes, congestion hotspots, emissions) and ensure they respect current filter settings.                                                                        | 12–16 h        | Milestone 3 |
| PDF documentation utilities                              | Integrate Markdown-to-PDF conversion utilities to generate reports and documentation artifacts directly from the application.                                                                      | 6–8 h          | Milestone 3 |
| JAR builder task                                         | Add a build task and documentation to produce a runnable JAR artifact for releases and demos.                                                                                                     | 4–6 h          | Milestone 3 |
| UX polish & styling                                      | Align UI styling to the design system (colors, spacing, typography) and refine controls for accessibility and readability.                                                                          | 8–10 h         | Milestone 3 |
| Milestone 3 project report                               | Write a report covering dashboard features, filtering/export workflow, and UI architecture updates.                                                                                                | 4–6 h          | Milestone 3 |

## Technology Stack

- **Java 17**
- **SUMO** (Simulation of Urban MObility)
- **libtraci** (Java bindings, `libs/libtraci-1.25.0.jar`)
- **libtracijni** (native JNI library, e.g. `lib/libtracijni.jnilib` for macOS)
- **Maven** (build and dependency management)
- **JavaFX** (GUI)
- **Apache FOP + Flexmark** (Markdown → PDF export)
- **Python 3** (for helper scripts)
- **Visual Studio Code** (recommended editor, with Java and Maven extensions)

## Project Structure

- [`pom.xml`](pom.xml): Maven configuration (includes libtraci JAR)
- [`README.md`](README.md): This file
- [`lib/`](lib): Native libraries (e.g. `libtracijni.jnilib` for macOS)
- [`libs/`](libs): Java libraries (`libtraci-1.25.0.jar`)
- [`src/main/java/`](src/main/java/): Java source code
  - `sim/`: Simulation core, managers, filters, models
  - `gui/`: JavaFX GUI (dashboard, map view, filters)
  - `csv/`: CSV export helper
  - `pdf/`: PDF export helper
- [`SumoConfig/`](SumoConfig): SUMO network, routes, and configuration files
- [`UmlDiagram/classUML_auto.mmd`](UmlDiagram/classUML_auto.mmd): Auto-generated UML class diagram (Mermaid format)
- [`scripts/`](scripts): Helper scripts
  - `java_to_mermaid.py`: Generates the UML diagram from Java code
  - `log_analyzer.py`, `run_log_analyzer.py`: Log file analysis (Python)
  - `requirements.txt`: Python dependencies
- [`logs/`](logs): Log files (created automatically)
- [`MarkdownToPdfFop.java`](src/main/java/pdf/MarkdownToPdfFop.java): For documenting into pdf

## Requirements

- **Java:** JDK 17 or newer
- **SUMO:** Installed and available in `PATH` or via the `SUMO_BINARY` environment variable
- **libtraci / libtracijni:**
  - Java bindings: `libs/libtraci-1.25.0.jar` (already included, referenced in `pom.xml`)
  - Native library: e.g. `lib/libtracijni.jnilib` for macOS, or the version from your SUMO installation for other OS
- **Maven:** For building and running the project
- **Python 3:** (optional, for scripts in the `scripts/` folder)

## Build and Run

### 1. Compile the Project

From the project root, run:

```sh
mvn clean compile
```

This command compiles all Java sources in `src/main/java` and adds `libs/libtraci-1.25.0.jar` to the classpath.

### 2. Package the Project

To build the project and create a distributable package (JAR), and to automatically generate the UML diagram, run:

```sh
mvn package
```

This command will:
- Compile the Java sources
- Run all steps up to the Maven `package` phase
- Execute the `scripts/java_to_mermaid.py` script (as configured in `pom.xml`) to generate or update the UML diagram at `UmlDiagram/classUML_auto.mmd`
- Create the packaged JAR file in the `target/` directory

### 2.1 Build a Runnable JAR

The project configures the Maven Assembly plugin to produce a self-contained JAR. Build it with:

```sh
mvn clean package
```

This produces:

- `target/app.jar` (fat JAR with dependencies)

### 2.2 Run the JAR

```sh
java -jar target/app.jar
```

If the native `libtracijni` library cannot be found, run with the library path set (macOS/Linux):

```sh
java -Djava.library.path=lib -jar target/app.jar
```

On Windows, you can provide the library path with:

```cmd
java -Djava.library.path=lib -jar target\app.jar
```

### 3. Run the Java Application

```sh
mvn exec:java
```

#### JVM startup options (default)

For faster and more stable startup, JVM options are defined in `.mvn/jvm.config` and are applied automatically when running `mvn exec:java`:

```text
-Xms2G
-Xmx4G
-XX:+UseG1GC
-XX:MaxGCPauseMillis=200
```

**ParallelGCThreads (optional):** The JVM chooses the thread count dynamically based on available CPU cores. If you want to override this (e.g., per machine), add `-XX:ParallelGCThreads=<n>` to `.mvn/jvm.config` or configure it via a local environment variable (e.g., `MAVEN_OPTS` or `JAVA_TOOL_OPTIONS`).

This will:

1. Load the native `libtracijni` library (by default from `lib/libtracijni.jnilib`)
2. Generate random vehicles using `RandomVehicles.randomVehicles(100)` and write them to `SumoConfig/routes.rou.gen.xml`
3. Start SUMO via libtraci with `SumoConfig/sumo.sumocfg`
4. Enter the simulation loop:
   - Step the simulation (`Simulation.step()`)
   - Read vehicle IDs and properties via `VehicleManager` / `SimVehicle`
   - Read traffic lights via `TrafficLightManager`
   - Print information to the console
   - Optionally modify vehicle speeds (e.g. at `t == 10`)

## SUMO Configuration and Manual Execution

You can also run SUMO manually for debugging or visualization:

### Run SUMO with GUI

- **Linux/macOS (if `sumo-gui` is in `PATH`):**
  ```sh
  sumo-gui -c SumoConfig/sumo.sumocfg
  ```
- **macOS (Homebrew default path):**
  ```sh
  /opt/homebrew/bin/sumo-gui -c SumoConfig/sumo.sumocfg
  ```
- **Windows (if SUMO is in `PATH`):**
  ```cmd
  sumo-gui -c SumoConfig\sumo.sumocfg
  ```
- **Windows (full path example):**
  ```cmd
  "C:\Program Files (x86)\Eclipse\Sumo\bin\sumo-gui.exe" -c SumoConfig\sumo.sumocfg
  ```

### Run SUMO Headless

- **Linux/macOS:**
  ```sh
  sumo -c SumoConfig/sumo.sumocfg
  ```
- **macOS (Homebrew path):**
  ```sh
  /opt/homebrew/bin/sumo -c SumoConfig/sumo.sumocfg
  ```
- **Windows:**
  ```cmd
  sumo -c SumoConfig\sumo.sumocfg
  ```

## OS-Specific Notes

The `Main` class selects the SUMO binary depending on the operating system:

- **Windows:**  
  `C:\Program Files (x86)\Eclipse\Sumo\bin\sumo-gui.exe`
- **macOS (Homebrew default):**  
  `/opt/homebrew/bin/sumo-gui`
- **Linux:**  
  `sumo-gui` (via `PATH`)

You can override this by setting the `SUMO_BINARY` environment variable:

- **macOS / Linux:**
  ```sh
  export SUMO_BINARY=/full/path/to/sumo-gui
  mvn exec:java
  ```
- **Windows (PowerShell):**
  ```powershell
  [System.Environment]::SetEnvironmentVariable("SUMO_BINARY","C:\\Users\\User\\Downloads\\sumo-win64-1.25.0\\sumo-1.25.0\\bin\\sumo-gui.exe","User")
  $env:SUMO_BINARY = "C:\\Path\\to\\sumo-gui.exe"
  mvn exec:java
  ```

## Exception Handling

The project includes a structured exception handling mechanism to manage domain-specific errors effectively. The following exceptions are defined:

- **ProjectException**: Base class for all project-specific runtime errors.
- **InitializationException**: Handles errors during the setup and initialization of components such as parsers and renderers.
- **SumoConfigException**: Manages errors related to SUMO configuration, including missing files and invalid structures.
- **MissingSumoConfigFileException**: Raised when the SUMO config file is missing or not set.
- **InvalidSumoConfigException**: Indicates syntactical or structural issues in the SUMO configuration file.
- **RouteGenerationException**: Captures errors during route generation, such as unsuitable networks or routing failures.
- **NoStartEdgesException**: Specific case where no suitable start edges can be determined from the network.

This structured approach allows for better error management and recovery strategies within the application.

## Logging

- Uses **SLF4J** (`slf4j-api`) and **Logback** (`logback-classic`) for logging (see `pom.xml`)
- Logback configuration: `src/main/resources/logback.xml` (rolling file appender to `logs/app.log` and console appender)
- Log directory: `logs/` at the project root (created automatically)
- View logs:
  - Unix: `tail -f logs/app.log`
  - PowerShell: `Get-Content logs\app.log -Wait`

## Log Analyzer (Optional)

In the `scripts/` folder, you will find a small log analyzer application written in Python. It is recommended to use a virtual environment:

```powershell
virtualenv .venv
.venv\Scripts\activate
```

To start the application, change into the `scripts` folder and run:

```powershell
py run_log_analyzer.py
```

Alternatively, if `streamlit` is installed:

```powershell
streamlit run log_analyzer.py
```

## Creating PDFs from Markdown

The class [`MarkdownToPdfFop`](src/main/java/pdf/MarkdownToPdfFop.java) accepts Markdown and a file path and generates a PDF from the Markdown. It converts Markdown to XSL-FO from the AST and then renders the PDF using Apache FOP.
### Usage
It provides a public static method `createPdf()` that accepts the input parameters and executes the conversion.
```java
MarkdownToPdfFop.createPdf(md, path);
```

## UML Class Diagram Generation

The script [`scripts/java_to_mermaid.py`](scripts/java_to_mermaid.py) automatically generates a current UML class diagram in Mermaid format from the Java source code.

**To run the script:**

```sh
cd scripts
python java_to_mermaid.py
```

The diagram will be saved as [`UmlDiagram/classUML_auto.mmd`](UmlDiagram/classUML_auto.mmd).

**Note:** The script is not executed automatically during the Maven build. You must run it manually to update the UML diagram after code changes.

### Viewing the UML Diagram in VS Code

If you use the [vscode-mermaid-preview](https://marketplace.visualstudio.com/items?itemName=vstirbu.vscode-mermaid-preview) extension, open the `.mmd` file and press:

- **Mac:** `Cmd` + `Shift` + `V`
- **Windows/Linux:** `Ctrl` + `Shift` + `V`

Or right-click the file and select "Open Preview".

## Development Notes

- **RandomVehicles:**
  - Reads all `<route>` IDs from `SumoConfig/routes.rou.xml`
  - Generates a configurable number of `<vehicle>` elements with random routes and departure times
  - Writes them together with a default `<vType>` into `SumoConfig/routes.rou.gen.xml`
- **Generated Files:**
  - `routes.rou.gen.xml` and `UmlDiagram/classUML_auto.mmd` are generated and can be excluded from version control (see `.gitignore`)
- **IDE:**
  - Visual Studio Code is recommended (Java and Maven extensions)

---

If you change any paths (e.g., SUMO binary location or libtracijni location), adjust:

- The relevant environment variables (`SUMO_BINARY`, `SUMO_HOME`, etc.)
- Or the constants in [`Main`](src/main/java/Main.java)