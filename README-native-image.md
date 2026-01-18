# Self-contained JavaFX Build (ohne externe Abhängigkeiten)

## Ziel

Erzeuge ein ausführbares Paket, das **keine separate JavaFX-Installation** und keine manuelle native Bibliothek benötigt – nur noch Java (JRE/JDK) muss installiert sein.

## Lösung: jlink + JavaFX + native libs

1. **jlink** baut ein eigenes Java-Laufzeit-Image mit allen benötigten Modulen und nativen Libs.
2. JavaFX wird als Maven-Dependency und als natives Modul eingebunden.
3. Die nativen Bibliotheken (`libtracijni.dll`, `libtracijni.jnilib`) werden ins Image kopiert.

---

## Schritt-für-Schritt

### 1. Maven-Plugin für jlink einrichten

Füge in der `pom.xml` unter `<build><plugins>` hinzu:

```xml
<plugin>
  <groupId>org.openjfx</groupId>
  <artifactId>javafx-maven-plugin</artifactId>
  <version>0.0.8</version>
  <executions>
    <execution>
      <id>create-runtime-image</id>
      <goals>
        <goal>jlink</goal>
      </goals>
      <configuration>
        <stripDebug>true</stripDebug>
        <compress>2</compress>
        <noHeaderFiles>true</noHeaderFiles>
        <noManPages>true</noManPages>
        <launcher>
          <name>sumo-traci-demo</name>
          <mainClass>sim.Main</mainClass>
        </launcher>
        <addModules>javafx.controls,javafx.graphics</addModules>
        <jlinkImageName>sumo-traci-demo-image</jlinkImageName>
      </configuration>
    </execution>
  </executions>
</plugin>
```

### 2. Image bauen

```sh
mvn clean javafx:jlink
```

Das erzeugt ein Verzeichnis `target/sumo-traci-demo-image/` mit einer eigenen Java-Laufzeitumgebung und Startskripten.

### 3. Native Bibliotheken kopieren

Kopiere die passenden nativen Bibliotheken in das Image:

- Windows: `lib/libtracijni.dll`
- macOS: `lib/libtracijni.jnilib`

Beispiel (Windows):

```sh
copy lib\libtracijni.dll target\sumo-traci-demo-image\bin\
```

Beispiel (macOS):

```sh
cp lib/libtracijni.jnilib target/sumo-traci-demo-image/bin/
```

### 4. Starten

- Windows:
  ```sh
  target\sumo-traci-demo-image\bin\sumo-traci-demo.bat
  ```
- macOS/Linux:
  ```sh
  target/sumo-traci-demo-image/bin/sumo-traci-demo
  ```

---

## Vorteile
- Keine JavaFX-Installation nötig
- Keine Modul- oder Pfadprobleme
- Nur noch Java (JRE/JDK) muss installiert sein
- Start per Doppelklick oder Skript

## Hinweise
- Das Image ist OS-spezifisch (Windows/macOS/Linux jeweils separat bauen)
- Die nativen Bibliotheken müssen zum OS passen
- Für portable Distribution: Image + natives Libfile + Konfigs bündeln
