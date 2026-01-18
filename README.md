# SUMO JavaFX Traffic Simulator

## Overview

This project is a JavaFX GUI application that controls SUMO (Simulation of Urban MObility) via the official libtraci Java bindings. The app ships with bundled SUMO configuration files and a native libtraci library so the JAR can be run standalone on another machine (SUMO itself must still be installed).

Key points:
- JavaFX GUI with dashboard and simulation controls
- libtraci Java bindings (libtraci.jar) included in the build
- Native libtraci library is bundled and extracted on first run
- SUMO config files are bundled and extracted on first run
- Logs are written next to the JAR

## Requirements

- **Java 17+**
- **SUMO** installed locally
  - Set `SUMO_HOME` or `SUMO_BINARY` so the app can find `sumo.exe` / `sumo-gui.exe`

## Build

From the project root:

```sh
mvn clean package
```

The runnable JAR will be created at `target/app.jar`.

## Run (Standalone JAR)

### Windows (PowerShell)

Set SUMO once per session and run the JAR:

```powershell
$env:SUMO_BINARY = "C:\Program Files (x86)\Eclipse\Sumo\bin\sumo.exe"
java --% -Djava.library.path=lib --enable-native-access=ALL-UNNAMED -jar app.jar
```

Or use `SUMO_HOME`:

```powershell
$env:SUMO_HOME = "C:\Program Files (x86)\Eclipse\Sumo"
java --% -Djava.library.path=lib --enable-native-access=ALL-UNNAMED -jar app.jar
```

### macOS / Linux

```sh
export SUMO_HOME=/path/to/sumo
java -Djava.library.path=lib --enable-native-access=ALL-UNNAMED -jar app.jar
```

## Bundled Files (Extracted on First Run)

The app extracts these assets automatically to the user profile:

- **SUMO configs** → `$HOME/.sumo-traci-demo/SumoConfig/`
- **Native libtraci** → `$HOME/.sumo-traci-demo/native/`

If you want to ship the JAR only, you do not need to copy the `SumoConfig/` or `lib/` folders.

## Project Structure

- [pom.xml](pom.xml): Maven build
- [src/main/java](src/main/java): Application source code
- [src/main/resources](src/main/resources): JavaFX CSS + logback config
- [SumoConfig](SumoConfig): SUMO configs (bundled into the JAR)
- [lib](lib): Native libtraci (bundled into the JAR)
- [target/app.jar](target/app.jar): Standalone JAR

## Logging

Logback writes logs next to the JAR:

- `app.log`
- `app.YYYY-MM-DD.N.log.gz`

To follow logs on Windows:

```powershell
Get-Content .\app.log -Wait
```

## Notes

- The internal GUI is the only GUI you should see. External `sumo-gui` is disabled by default.
- If you see warnings about `SUMO_HOME`, set it to your SUMO install directory.
- If SUMO cannot start, the app will close after logging the failure in `app.log`.