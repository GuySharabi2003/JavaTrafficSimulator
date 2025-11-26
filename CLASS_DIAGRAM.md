# UML Klassendiagramm - SUMO TraCI Projekt

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                                      Main                                       │
├─────────────────────────────────────────────────────────────────────────────────┤
│ - os: String                                                                    │
│ - sumoBinary: String                                                            │
│ - configFile: String                                                            │
├─────────────────────────────────────────────────────────────────────────────────┤
│ + main(args: String[]): void                                                    │
└─────────────────────────────────────────────────────────────────────────────────┘
                                        ▲
                    ┌───────────────────┼───────────────────┐
                    │                   │                   │
                    ▼                   ▼                   ▼
    ┌──────────────────────────┐  ┌──────────────────────────┐  ┌──────────────────────────┐
    │     VehicleManager       │  │  TrafficLightManager     │  │  SumoTraciConnection        │
    ├──────────────────────────┤  ├──────────────────────────┤  ├──────────────────────────┤
    │ - conn: SumoTraciConnection│ │ - conn: SumoTraciConnection│ │ (externe Bibliothek)   │
    ├──────────────────────────┤  ├──────────────────────────┤  ├──────────────────────────┤
    │ + getVehicles(): List<V> │  │ + getAllTrafficLights(): │  │ + runServer(): void      │
    │ + getVehicle(id): V      │  │   List<String>           │  │ + do_timestep(): void    │
    │ + getPosition(id): Pos2D │  │ + getCurrentPhase(id):   │  │ + do_job_get(): Object   │
    │ + getVehicleSpeed(id)    │  │   String                 │  │ + do_job_set(): void     │
    │ + getVehicleRoad(id)     │  │ + setPhase(id, idx)      │  │ + close(): void          │
    │ + getVehicleLane(id)     │  │ + setPhaseDuration(id)   │  └──────────────────────────┘
    │ + getVehicleLaneIndex(id)│  └──────────────────────────┘
    │ + getVehicleRoute(id)    │
    │ + getVehicleType(id)     │
    │ + getVehicleLength(id)   │
    │ + getVehicleWidth(id)    │
    │ + getVehicleAngle(id)    │
    │ + setVehicleSpeed(id)    │
    │ + slowDownVehicle(id)    │
    │ + accelerateVehicle(id)  │
    │ + changeVehicleLane(id)  │
    │ + moveVehicleToXY(...)   │
    │ + setVehicleRoute(id)    │
    │ + getVehiclesOnRoad(id)  │
    │ + getVehiclesOnLane(...) │
    │ + isVehicleOnRoad(...)   │
    │ + isVehicleOnLane(...)   │
    │ + getVehiclesOnRoute(id) │
    │ + getNextTLS(vehicleId)  │
    │ + stopAllVehicles()      │
    │ + rerouteVehicle(id)     │
    └──────────────────────────┘
                    ▲
                    │ creates/manages
                    │
                    ▼
    ┌──────────────────────────────┐
    │         Vehicle              │
    ├──────────────────────────────┤
    │ - id: String                 │
    │ - conn: SumoTraciConnection  │
    ├──────────────────────────────┤
    │ + getId(): String            │
    │ + getPosition(): SumoPos2D    │
    │ + getSpeed(): double         │
    │ + getAngle(): double         │
    │ + getRoadId(): String        │
    │ + getLaneId(): String        │
    │ + getLaneIndex(): int        │
    │ + getRouteID(): String       │
    │ + getTypeID(): String        │
    │ + getNextTLS(): SumoNextTLS  │
    │ + getLength(): double        │
    │ + getWidth(): double         │
    │ + setSpeed(speed): void      │
    │ + setRoute(id, edges): void  │
    │ + slowDown(decel, until)     │
    │ + changeLane(idx, duration)  │
    │ + moveToXY(edge, lane, ...)  │
    │ + toString(): String         │
    └──────────────────────────────┘
                    ▲
                    │ uses
                    │
                    └────────────────────────────────────────────┐
                                                                 │
                                                    ┌────────────┴──────────┐
                                                    │                       │
                                                    ▼                       ▼
                                ┌──────────────────────────┐  ┌──────────────────────────┐
                                │  SumoPosition2D          │  │  SumoNextTLS             │
                                ├──────────────────────────┤  ├──────────────────────────┤
                                │ (externe Bibliothek)     │  │ (externe Bibliothek)     │
                                │ Repräsentiert 2D Pos.    │  │ Nächste Ampel-Info       │
                                └──────────────────────────┘  └──────────────────────────┘


BEZIEHUNGEN:
═══════════
Main           ──[uses]──→ VehicleManager
Main           ──[uses]──→ TrafficLightManager
VehicleManager ──[uses]──→ SumoTraciConnection
TrafficLightManager ──[uses]──→ SumoTraciConnection
VehicleManager ──[creates/manages]──→ Vehicle
Vehicle        ──[uses]──→ SumoTraciConnection
Vehicle        ──[returns]──→ SumoPosition2D
Vehicle        ──[returns]──→ SumoNextTLS


EXTERNE ABHÄNGIGKEITEN (aus libtraci):
═════════════════════════════════════
- it.polito.appeal.traci.SumoTraciConnection
- de.tudresden.sumo.objects.SumoPosition2D
- de.tudresden.sumo.objects.SumoNextTLS
- de.tudresden.sumo.objects.SumoStringList
- de.tudresden.sumo.cmd.Vehicle
- de.tudresden.sumo.cmd.Trafficlight
```

---

## Beschreibung der Klassen

### **Main**
- **Zweck**: Entry-Point der Anwendung
- **Verantwortung**: 
  - Initialisiert die SUMO-Verbindung
  - Erstellt VehicleManager und TrafficLightManager
  - Läuft die Hauptschleife (Simulation über 100 Ticks)
  - Verwaltet die Fehlerbehandlung

### **VehicleManager**
- **Zweck**: Verwaltet alle Fahrzeuge in der Simulation
- **Verantwortung**:
  - Ruft Fahrzeuglisten ab
  - Erstellt Vehicle-Objekte
  - Bietet Convenience-Methoden für Fahrzeug-Operationen
  - Filtert Fahrzeuge nach Straße, Spur oder Route

### **Vehicle**
- **Zweck**: Wrapper für ein einzelnes SUMO-Fahrzeug
- **Verantwortung**:
  - Speichert die Fahrzeug-ID
  - Bietet Getter für Fahrzeugeigenschaften
  - Bietet Setter zum Steuern des Fahrzeugs
  - Delegiert Befehle an SumoTraciConnection

### **TrafficLightManager**
- **Zweck**: Verwaltet alle Ampeln in der Simulation
- **Verantwortung**:
  - Ruft alle Ampel-IDs ab
  - Gibt aktuellen Ampelphasenzustand zurück
  - Setzt Ampelphasen
  - Ändert Phasendauern

### **SumoTraciConnection** (extern)
- **Zweck**: Verbindung zum SUMO-Server
- **Verantwortung**:
  - Verwaltet TCP/IP-Verbindung
  - Sendet Befehle an SUMO
  - Empfängt Antworten von SUMO

