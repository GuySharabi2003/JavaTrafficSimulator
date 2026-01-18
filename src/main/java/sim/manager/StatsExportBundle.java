package sim.manager;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Aggregated statistics bundle for exporting dashboard data.
 * Sections are ordered and values can be scalars, maps, or lists.
 */
public final class StatsExportBundle {
    private final LinkedHashMap<String, Object> sections = new LinkedHashMap<>();

    public Map<String, Object> getSections() {
        return sections;
    }

    public void addSection(String title, Object value) {
        sections.put(title, value);
    }

    public void prependSection(String title, Object value) {
        LinkedHashMap<String, Object> copy = new LinkedHashMap<>();
        copy.put(title, value);
        copy.putAll(sections);
        sections.clear();
        sections.putAll(copy);
    }
}
