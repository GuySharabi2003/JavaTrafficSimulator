# Technical Documentation

## SUMO + libtraci Java Architecture

---

## Table of Contents

1. Overview
2. Goals and Scope
3. System Context
4. Requirements
5. Technology Stack
6. Project Structure
7. Build and Run Process
8. Configuration and Runtime Environment
9. Architecture Overview
10. Architectural Decisions
11. Runtime Flow and Simulation Loop (Deep Dive)
12. Threading and State Model
13. Core Components Explained
14. Data Model
15. Traffic Light Controllers
16. Map and Polygon Parsing
17. Rendering and GUI Architecture
18. Statistics and Export
19. Logging and Error Handling
20. Scripts and Tools
21. Quality Assurance and Testing
22. Performance Considerations
23. Known Limitations
24. How to Extend the System (Developer Guide)
25. Common Pitfalls
26. Glossary

---

## 1. Overview

This project is a Java-based integration of **SUMO (Simulation of Urban Mobility)** using the official TraCI bindings **libtraci/libtracijni**. It provides:

* A **graphical JavaFX application** for visualization and interaction
* A **console-based reference architecture** for clarity, testing, and education
* A modular architecture for simulation control, analysis, and extensibility

The system supports:

* Starting and controlling SUMO from Java
* Real-time visualization of vehicles and traffic lights
* Extensible traffic light controller strategies
* Simulation statistics collection and export
* Clear architectural separation between infrastructure and domain logic

The project is both a **functional application** and an **educational architecture example** for TraCI-based systems.

---

## 2. Goals and Scope

### Goals

* Provide a structured Java architecture for controlling SUMO
* Enable real-time visualization via JavaFX
* Allow extensible traffic light controller strategies
* Provide extensible statistics collection and export
* Support maintainable further development

### Out of Scope

* Full feature parity with the official SUMO GUI
* High-performance simulation for very large networks
* Distributed or execution

---

## 3. System Context

The system runs as a **local desktop application**.

External dependencies:

* SUMO installation
* Java 17 runtime
* Native libtraci library

Inputs:

* SUMO configuration files (.sumocfg, .net.xml, .rou.xml, .poly.xml)

Outputs:

* Log files
* CSV / PDF exports
* Generated UML diagrams

---

## 4. Requirements

### Functional Requirements

* Start and stop SUMO from Java
* Query vehicle and traffic light data
* Display simulation visually
* Allow user interaction (pause, step, change controller selection)
* Provide statistics and export functionality

### Non-Functional Requirements

* Cross-platform (Windows, macOS, Linux)
* Modular architecture
* Understandable for students and developers
* Stable enough for medium-sized simulations

---

## 5. Technology Stack

* Java 17
* Maven
* SUMO
* libtraci / libtracijni
* JavaFX
* SLF4J + Logback
* Python 3 (helper scripts)

Concrete artifacts:

* `libs/libtraci-1.25.0.jar` – official Java API
* `lib/libtracijni.*` – native JNI binding (platform dependent)

---

## 6. Project Structure

The project intentionally contains **two architectural layers**.

### 6.1 High-Level Layered Architecture (GUI System)

Packages:

* `gui` – All JavaFX UI components and rendering
* `sim.core` – Simulation orchestration
* `sim.manager` – Domain managers (vehicles, statistics, traffic lights, routes)
* `sim.model` – Immutable snapshot objects
* `sim.control` – Traffic light controller strategies
* `sim.config` – Configuration, parsing, dialogs
* `exceptdif` – Custom exception hierarchy
* `csv`, `pdf` – Export utilities

This enforces strict **separation of concerns**:

> The GUI never directly accesses TraCI.

---

### 6.2 Console Reference Architecture

A minimal reference architecture is provided for transparency and educational clarity.

Key components:

* `Main.java` – Simulation orchestrator
* `VehicleManager.java` – All vehicle-related TraCI access
* `TrafficLightManager.java` – All TLS-related TraCI access
* `RandomVehicles.java` – Dynamic generation of routes and vehicles
* `SimVehicle.java` – Planned immutable snapshot model
* `SumoConfig/` – SUMO configuration files
* `scripts/` – Python-based UML/log tools
* `documentation/` – Generated PDFs and Javadoc

This layer deliberately avoids frameworks to expose the architectural principles clearly.

---

## 7. Build and Run Process

Build:

```bash
mvn clean compile
mvn package
```

Run:

```bash
mvn exec:java
```

At runtime:

1. Native libtraci library is loaded
2. Configuration is read
3. SUMO process is started
4. Simulation loop begins
5. GUI updates continuously

---

## 8. Configuration and Runtime Environment

Configuration is centralized in `SimConfig`.

Key responsibilities of `SimConfig`:

* Simulation speed and step length
* Traffic light controller strategy
* Logging options
* Spawning behavior
* Export configuration

The GUI allows editing these values via `SimConfigDialog`.

---

## 9. Architecture Overview

The system uses a layered architecture:

```
GUI (JavaFX)
   ↓
ViewModel
   ↓
SimulationController
   ↓
Managers (Vehicle, TrafficLight, Statistics, Route, Edge)
   ↓
libtraci / SUMO
```

This ensures that:

* The GUI never directly accesses TraCI
* Business logic is testable without UI
* External integration is isolated
### Console Reference Execution Flow

```
Main
 ├─ resolves sumo binary path
 ├─ creates SumoTraciConnection
 ├─ initializes VehicleManager
 ├─ initializes TrafficLightManager
 └─ while running:
      ├─ do_timestep()
      ├─ query vehicles
      └─ query traffic lights
```

Guarantees:

* No TraCI access outside managers
* Clear ownership of responsibilities
* Clean extensibility

---

## 10. Architectural Decisions

### Why Manager classes?

Managers encapsulate domain-specific TraCI usage:

* Prevent uncontrolled API access
* Improve testability
* Enable refactoring

### Why immutable snapshot models?

`SimVehicle` and `SimTrafficLight` represent **snapshots** of the current simulation state. This avoids inconsistent data when used across threads and simplifies rendering logic.

### Why ViewModel layer?

The ViewModel abstracts UI state from the simulation. This allows GUI elements to be replaced or extended without touching simulation logic.

---

## 11. Runtime Flow and Simulation Loop (Deep Dive)

### Startup Sequence

1. `Main.main()` starts JavaFX
2. `SimulationGUI.start()` builds UI
3. User selects map configuration
4. `SimulationController.start()` starts SUMO via TraCI
5. A simulation loop thread begins

### Per-Tick Execution

Each tick executes the following sequence:

1. `SimulationController.step()`
2. `VehicleManager.updateCache()` retrieves all vehicles
3. `TrafficLightManager` updates TLS states
4. `StatisticsManager` aggregates metrics
5. ViewModel notifies GUI listeners
6. JavaFX redraws `SimulationPanel`

This sequence is critical. Any new feature interacting with simulation data must respect this lifecycle.

---

## 12. Threading and State Model

Two primary threads exist:

* **JavaFX Application Thread**

  * Responsible for all UI updates
  * Must never perform blocking TraCI calls

* **Simulation Thread**

  * Executes simulation loop
  * Calls TraCI APIs
  * Updates managers

Thread rule:

> Managers and controller run in simulation thread. GUI only reads snapshots.

Violating this can cause freezes or race conditions.

---

## 13. Core Components

### Main (Console Orchestrator)

Responsibilities:

* Resolve SUMO binary path
* Start simulation
* Initialize managers
* Execute simulation loop

Contains orchestration logic that may later be refactored into a dedicated controller.

---

### VehicleManager

Encapsulates all vehicle TraCI calls:

* ID
* Position
* Speed
* Road, lane
* Angle
* Width, length, type
* Next traffic light (NextTLS)

Must be the only vehicle-related TraCI entry point.

---

### TrafficLightManager

Encapsulates TLS-related TraCI access:

* Retrieve all TLS IDs
* Query current phase
* Future: apply phase changes and external control

Direct TraCI access outside this manager is an architectural violation.

---

## 14. Data Model

### SimVehicle

Represents a consistent snapshot of vehicle state. Used for:

* Rendering
* Filtering
* Statistics

### SimTrafficLight

Represents a snapshot of one traffic light.

These classes should remain mostly immutable. If extension is needed, prefer creating new fields rather than mutating existing state.

---

## 15. Traffic Light Controllers

All controllers implement `InterfaceTrafficLightController`.

Controllers are invoked once per simulation tick by the controller layer.

Examples:

* Random controller → educational baseline
* RoundRobin → predictable baseline
* Adaptive controller → demonstrates algorithmic extension

New controllers can be added without modifying GUI or manager logic.

---

## 16. Map and Polygon Parsing

Map parsing is intentionally isolated in `SimulationMapParser` because:

* XML files can be large
* Streaming parsing used for memory efficiency
* Parsing isolated from GUI and simulation logic

---

## 17. Rendering and GUI Architecture

Rendering follows a layered canvas design:

* Static layer: network and polygons
* Dynamic layer: vehicles and traffic lights
* Overlay layer: selection and highlighting

This design minimizes redraw cost and isolates rendering complexity.

The GUI communicates with simulation exclusively via ViewModel interfaces.

---

## 18. Statistics and Export

Statistics are derived, never directly queried from GUI.

The `StatisticsManager` acts as the single source of truth for KPIs.

Export pipelines:

* Statistics → StatsExportBundle
* Bundle → CSV 
* Bundle → Markdown → PDF

---

## 19. Logging and Error Handling

Logging is handled centrally using SLF4J + Logback.

All domain-specific failures should use project-specific exceptions (e.g., `SumoConfigException`) instead of generic RuntimeExceptions.

---

## 20. Scripts and Tooling

* UML generation scripts (Python)
* Log analysis scripts
* Used for development support, not runtime

---

## 21. Quality Assurance and Testing

Current testing focus:

* Managers
* Parsers
* Controller logic

GUI testing is manual by design.

New contributors are encouraged to add unit tests when extending core logic.

---

## 22. Performance Considerations

Key performance techniques used:

* Caching frequently accessed data
* Viewport culling during rendering
* Tile-based polygon indexing
* Snapshot-based data transfer to GUI

Performance-sensitive code is primarily located in:

* SimulationMapParser
* SimulationPanel
* StatisticsManager

---

## 23. Known Limitations

* Rendering performance degrades with very large networks
* Limited automated test coverage
* High memory usage for large simulations

---

## 24. Developer Guide (Extension Patterns)

### Adding a New Traffic Light Controller

1. Create class in `sim.control`
2. Implement `InterfaceTrafficLightController`
3. Register controller in configuration / factory
4. Test via GUI

### Adding a New Statistic

1. Extend `StatisticsManager`
2. Add aggregation logic
3. Expose via snapshot
4. Bind to GUI if needed

### Adding a New GUI Panel

1. Create panel in `gui`
2. Bind data via ViewModel
3. Never call TraCI directly

---

## 25. Common Pitfalls

* Calling TraCI from GUI thread → freezes
* Modifying snapshot objects → inconsistent UI behavior
* Bypassing managers → architecture erosion
* Performing heavy computation in JavaFX callbacks

---

## 26. Glossary

* **SUMO** – Simulation of Urban Mobility
* **TraCI** – Traffic Control Interface
* **libtraci** – Official TraCI bindings
* **Tick** – One simulation step
* **TLS** – Traffic Light Signal
* **Snapshot** – Immutable state representation
