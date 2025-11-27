# Java to Mermaid UML Diagram Generator

Automatischer Python-Code zur Konvertierung eines Java-Projekts in ein Mermaid-UML-Klassendiagramm.

## Features

✅ **Automatische Klassenanalyse**
- Extrakt alle öffentlichen und geschützten Klassen
- Erfasst Felder mit Visibility-Modifiern (+, -, #, ~)
- Erfasst alle öffentlichen Methoden mit Parametern und Rückgabtypen
- Markiert statische Elemente mit `$`

✅ **Beziehungserfassung**
- Analysiert Klassenfelder und deren Abhängigkeiten
- Erfasst externe SUMO/TRACI-Abhängigkeiten
- Generiert automatisch `uses` Beziehungen

✅ **Mermaid-Diagramm-Generierung**
- Erstellt `.mmd` Dateien im Mermaid-Format
- Unterstützt generische Typen (z.B. `List~Vehicle~`)
- Formatiert Sichtbarkeit und statische Modifizierer korrekt

## Installation

```bash
# Python 3.7+ ist erforderlich
python --version

# Keine externen Dependencies nötig - verwendet nur Standard-Library
```

## Verwendung

```bash
cd /path/to/your/java/project
python java_to_mermaid.py
```

### Output

Das Skript erstellt automatisch:
- `classUML_auto.mmd` - Das generierte Mermaid-Diagramm
- Konsolen-Output mit:
  - Anzahl gefundener Klassen
  - Feld und Methodenzahl pro Klasse
  - Erfasste Beziehungen zwischen Klassen

## Struktur des Codes

### 1. `JavaClass`
Repräsentiert eine einzelne Java-Klasse mit:
- Name, Dateipfad
- Felder und Methoden
- Imports

### 2. `JavaParser`
Parst Java-Dateien und extrahiert:
- Klassendefinitionen aus dem Quellcode
- Felder mit Visibility-Modifiern
- Öffentliche Methoden mit Signaturen
- Import-Statements

**Parsing-Logik:**
- Findet die Klassendefinition mit Regex
- Extrahiert nur class-level Felder (nicht lokale Variablen in Methoden)
- Entfernt Methodenkörper vor Feldanalyse für Präzision
- Überspringt private Methoden und Konstanten (UPPER_CASE)

### 3. `RelationshipExtractor`
Extrahiert Beziehungen zwischen Klassen durch:
- Analyse von Feldtypen
- Unterstützung für Generics (List~Type~)
- Import-Analyse für externe Abhängigkeiten
- Deduplizierung von Beziehungen

### 4. `MermaidGenerator`
Erzeugt Mermaid-Diagramme:
- Formatiert Klassenelemente
- Fügt externe Klassen hinzu
- Generiert Beziehungslinien mit Labels

## Beispiel-Ausgabe

```mermaid
classDiagram
    direction TB

    class SumoTraciConnection {
        <<external>>
    }

    class VehicleManager {
        -conn: SumoTraciConnection
        +getVehicles() List~Vehicle~
        +getVehiclesOnRoad(roadId: String) List~Vehicle~
    }

    class Vehicle {
        -id: String
        -conn: SumoTraciConnection
        +getPosition() SumoPosition2D
        +setSpeed(speed: double) void
    }

    VehicleManager --> Vehicle : uses
    VehicleManager --> SumoTraciConnection : uses
```

## Konfiguration

Bearbeite die `main()` Funktion um den Projektpfad anzupassen:

```python
project_path = r"path/to/your/java/project"
```

Das Skript erwartet folgende Struktur:
```
your-project/
├── src/
│   ├── Class1.java
│   ├── Class2.java
│   └── ...
└── java_to_mermaid.py
```

## Einschränkungen

⚠️ **Bekannte Limitationen:**
- Innere Klassen werden nicht separat erfasst
- Interfaces werden wie gewöhnliche Klassen behandelt
- Anonyme Klassen werden ignoriert
- Generische Constraints werden vereinfacht (z.B. `List<? extends T>` → `List`)
- Package-private Felder werden als `~` Sichtbarkeit angezeigt

## Fehlerbehandlung

Das Skript:
- Überspringt Dateien, die nicht gelesen werden können
- Ignoriert unparsbare Klassen
- Gibt Warnungen aus, wenn Verzeichnisse nicht existieren
- Setzt fort, auch wenn einzelne Dateien fehlerhafte Java-Syntax haben

## Verwendete UML-Symbole

| Symbol | Bedeutung |
|--------|-----------|
| `+` | Public |
| `-` | Private |
| `#` | Protected |
| `~` | Package-private |
| `$` | Statisch |
| `<<external>>` | Externe Abhängigkeit |
| `--> : uses` | Nutzungsbeziehung |

## Tipps & Tricks

### Mermaid-Diagramme anzeigen
1. **VS Code**: Installiere die "Markdown Preview Mermaid Support" Extension
2. **GitHub**: `.mmd` Dateien werden automatisch gerendert
3. **Online**: https://mermaid.live/ zum Anschauen

### Ergebnis mit original classUML.mmd vergleichen
```bash
diff classUML.mmd classUML_auto.mmd
```

### Automatisches Update
Erstelle ein Skript um regelmäßig die Diagramme zu generieren:
```bash
#!/bin/bash
cd /path/to/project
python java_to_mermaid.py
```

## Lizenz

Dieses Skript steht zur freien Verwendung zur Verfügung.
