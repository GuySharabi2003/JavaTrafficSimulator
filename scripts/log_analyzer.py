# log viwer for Streamlit
# Reads log files from a directory, allows filtering by level and logger,
# and displays the results in a web UI with options to copy or download the filtered logs.
# AI disclaimer at the end of the file.

import os
import re
import gzip
import io
import streamlit as st


# --- Einstellungen/Defaults (per Env überschreibbar) ---
LOG_DIR = os.environ.get("LOG_DIR", "../logs")
DEFAULT_FILE = os.environ.get("LOG_FILE", "app.log")
MAX_RETURN_LINES = 5000  # Sicherheit, um die UI nicht zu fluten

# Regex passend zu deinem Pattern:
# 2025-12-14 13:35:26 DEBUG [optional thread] sim.Main - Message...
LINE_RE = re.compile(
    r"^(?P<ts>\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2})\s+"
    r"(?P<level>[A-Z]+)\s+"
    r"(?:\[[^\]]+\]\s+)?"            # optional [thread]
    r"(?P<logger>[\w\.\$]+)\s+-\s+"
    r"(?P<msg>.*)$"
)

VALID_LEVELS = ["", "ERROR", "WARN", "INFO", "DEBUG"]  # "" = alle


def iter_lines(filepath: str):
    """Zeilen aus .log oder .log.gz lesen."""
    if filepath.endswith(".gz"):
        with gzip.open(filepath, "rt", encoding="utf-8", errors="replace") as f:
            for line in f:
                yield line.rstrip("\n")
    else:
        with open(filepath, "r", encoding="utf-8", errors="replace") as f:
            for line in f:
                yield line.rstrip("\n")


def parse_line(line: str):
    m = LINE_RE.match(line)
    if not m:
        return None
    d = m.groupdict()
    return {
        "timestamp": d["ts"],
        "level": d["level"],
        "logger": d["logger"],
        "message": d["msg"],
        "raw": line,
    }


def list_log_files() -> list[str]:
    if not os.path.isdir(LOG_DIR):
        return []
    files = [
        f for f in sorted(os.listdir(LOG_DIR))
        if f.endswith(".log") or f.endswith(".log.gz")
    ]
    return files


def collect_loggers(path: str, limit: int = 2000) -> list[str]:
    seen = set()
    try:
        for line in iter_lines(path):
            p = parse_line(line)
            if p:
                seen.add(p["logger"])
            if len(seen) >= limit:
                break
    except FileNotFoundError:
        return []
    return sorted(seen)


# ---------------- UI ----------------
st.set_page_config(page_title="Log Viewer", layout="wide")
st.title("Log Viewer (Streamlit)")

# Links: Datei/Filter – Rechts: Aktionen
cols = st.columns([1.4, 1.1, 1.3, 1.2, 0.9, 0.9])

# Logfile-Auswahl
files = list_log_files()
default_index = 0
if DEFAULT_FILE in files:
    default_index = files.index(DEFAULT_FILE)

selected_file = cols[0].selectbox(
    "Logfile",
    options=files or ["(kein Log gefunden)"],
    index=default_index if files else 0,
    disabled=not files,
)

# Level-Filter
level = cols[1].selectbox("Level", options=VALID_LEVELS, format_func=lambda v: v or "(alle)")

# Logger/“File“-Filter (entspricht Java-Klasse, weil dein Pattern %logger nutzt)
loggers = []
selected_logger = ""
if files:
    path = os.path.join(LOG_DIR, selected_file)
    loggers = collect_loggers(path)
selected_logger = cols[2].selectbox(
    "File (Logger/Klasse)", options=[""] + loggers, format_func=lambda v: v or "(alle)"
)

# Reset-Button
if cols[3].button("Filter zurücksetzen"):
    level = ""
    selected_logger = ""
    # Streamlit-Selects auf den ersten Eintrag setzen
    st.experimental_set_query_params()  # noop, verhindert State-Vererbung
    st.rerun()

# Kopieren & Reload Buttons (reload = einfach rerun)
copy_requested = cols[4].button("Logs kopieren")
if cols[5].button("Neu laden"):
    st.rerun()

st.divider()

# Logs lesen & filtern
lines_out = []
count = 0
if files:
    path = os.path.join(LOG_DIR, selected_file)
    try:
        for line in iter_lines(path):
            p = parse_line(line)
            if not p:
                continue
            if level and p["level"] != level:
                continue
            if selected_logger and p["logger"] != selected_logger:
                continue

            lines_out.append(p["raw"])
            count += 1
            if count >= MAX_RETURN_LINES:
                break
    except FileNotFoundError:
        st.warning("Die gewählte Logdatei wurde nicht gefunden.")

# Anzeige
log_text = "\n".join(lines_out)
st.caption(f"{count} Zeilen angezeigt{', begrenzt' if count >= MAX_RETURN_LINES else ''}.")
st.code(log_text or "(keine passenden Einträge)")

# Download-Button (praktisch neben 'Kopieren')
download_buf = io.BytesIO(log_text.encode("utf-8"))
st.download_button("Gefilterte Logs herunterladen", data=download_buf, file_name="filtered.log", mime="text/plain")

# Kopieren in die Zwischenablage (per JS über components)
# Streamlit bietet (noch) keine native Clipboard-API, deshalb ein kleiner Hack:
if copy_requested and log_text:
    st.components.v1.html(
        f"""
        <textarea id="__copy__" style="position:fixed;left:-9999px;">{log_text}</textarea>
        <script>
        const ta = document.getElementById("__copy__");
        ta.select(); ta.setSelectionRange(0, 999999);
        try {{
          const ok = document.execCommand('copy');
          window.parent.postMessage({{copied: ok}}, "*");
        }} catch(e) {{
          window.parent.postMessage({{copied: false, error: e.toString()}}, "*");
        }}
        </script>
        """,
        height=0,
    )
    st.success("Logs wurden in die Zwischenablage kopiert.")

# Hinweise
with st.expander("Hinweis zum 'File'-Filter"):
    st.markdown(
        "Deine Logzeilen enthalten als *File* den **Logger/klassennamen** (z. B. `sim.Main`). "
        "Wenn du den echten Quell-Dateinamen filtern möchtest, erweitere dein Logback-Pattern um `%file` "
        "(ggf. `%line`) und passe die Regex im Skript an."
    )

# Written by gpt 5.2
# prompt: "schreibe ein python script welches eine frontend view mit streamlit auf meine logs bereitstellt. Es soll 2 fiter kriterien bereitstellen: level(info, debug, warn, error), file.
# Ist kein Filter ausgewähalt wird alles angezeigt. Die filter müssen auch zurück gesetzt werden können.
# Die angezeigten logs sollen mit einem knopf in die zwischenablage kopiert werden sollen.

# So sieht meine log datei aus:

# ```logs
# 2025-12-14 13:35:26 DEBUG s.c.RandomTrafficLightController - TLS C1 RANDOM switch from 3 to 2 (duration=12)
# 2025-12-14 13:35:26 DEBUG s.c.RandomTrafficLightController - TLS C4 RANDOM switch from 3 to 2 (duration=40)
# 2025-12-14 13:35:26 DEBUG s.c.RandomTrafficLightController - TLS E1 RANDOM switch from 2 to 1 (duration=28)
# 2025-12-14 13:36:21 INFO  sim.Main - Starting SUMO simulation
# 2025-12-14 13:36:21 DEBUG sim.Main - Loading native library from D:\Documents\Uni\UAS\5.Semester\java\java project-1\lib\libtracijni.dll
# 2025-12-14 13:36:21 INFO  sim.Main - Native TraCI library loaded
# 2025-12-14 13:36:21 INFO  sim.Main - Using SUMO binary: C:\Program Files (x86)\Eclipse\Sumo\bin\sumo.exe
# 2025-12-14 13:36:21 INFO  sim.RandomVehicles - Loaded 100 route ids from routes.rou.xml
# 2025-12-14 13:36:21 INFO  sim.Main - Prepared 100 initial random vehicles
# 2025-12-14 13:36:21 DEBUG sim.Main - Built SUMO command: ["C:\Program Files (x86)\Eclipse\Sumo\bin\sumo.exe", -c, SumoConfig/sumo.sumocfg, --step-length, 1.0]
# 2025-12-14 13:49:17 INFO  [sim.Main.main()] sim.Main - Starting SUMO simulation
# 2025-12-14 13:49:17 DEBUG [sim.Main.main()] sim.Main - Loading native library from D:\Documents\Uni\UAS\5.Semester\java\java project-1\lib\libtracijni.dll
# 2025-12-14 13:49:17 INFO  [sim.Main.main()] sim.Main - Native TraCI library loaded
# 2025-12-14 13:49:17 INFO  [sim.Main.main()] sim.Main - Using SUMO binary: C:\Program Files (x86)\Eclipse\Sumo\bin\sumo.exe
# 2025-12-14 13:49:17 INFO  [sim.Main.main()] sim.RandomVehicles - Loaded 100 route ids from routes.rou.xml
# 2025-12-14 13:49:17 INFO  [sim.Main.main()] sim.Main - Prepared 100 initial random vehicles
# 2025-12-14 13:49:17 DEBUG [sim.Main.main()] sim.Main - Built SUMO command: ["C:\Program Files (x86)\Eclipse\Sumo\bin\sumo.exe", -c, SumoConfig/sumo.sumocfg, --step-length, 1.0]
# 2025-12-14 13:58:37 INFO  [sim.Main.main()] sim.Main - Starting SUMO simulation
# 2025-12-14 13:58:37 DEBUG [sim.Main.main()] sim.Main - Loading native library from D:\Documents\Uni\UAS\5.Semester\java\java project-1\lib\libtracijni.dll
# 2025-12-14 13:58:37 INFO  [sim.Main.main()] sim.Main - Native TraCI library loaded
# 2025-12-14 13:58:37 INFO  [sim.Main.main()] sim.Main - Using SUMO binary: C:\Program Files (x86)\Eclipse\Sumo\bin\sumo.exe
# 2025-12-14 13:58:37 INFO  [sim.Main.main()] sim.RandomVehicles - Loaded 100 route ids from routes.rou.xml
# 2025-12-14 13:58:37 INFO  [sim.Main.main()] sim.Main - Prepared 100 initial random vehicles
# 2025-12-14 13:58:37 DEBUG [sim.Main.main()] sim.Main - Built SUMO command: ["C:\Program Files (x86)\Eclipse\Sumo\bin\sumo.exe", -c, SumoConfig/sumo.sumocfg, --step-length, 1.0]
# 2025-12-14 13:59:14 INFO  [JavaFX Application Thread] gui.SimulationPanel - CLICK canvas: 179.0, 784.0
# ```# Ende Prompt