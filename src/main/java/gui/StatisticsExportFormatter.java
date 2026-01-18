package gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import sim.manager.StatsExportBundle;

/**
 * Utility to format statistics export bundles for PDF/CSV output.
 */
public final class StatisticsExportFormatter {
    private StatisticsExportFormatter() {
    }

    public static String toMarkdown(StatsExportBundle bundle, String title) {
        StringBuilder sb = new StringBuilder(32_768);
        if (title != null && !title.isBlank()) {
            sb.append("# ").append(title).append("\n\n");
        }
        for (Map.Entry<String, Object> section : bundle.getSections().entrySet()) {
            appendSectionMarkdown(sb, section.getKey(), section.getValue(), 2);
        }
        return sb.toString();
    }

    public static List<String[]> toCsvRows(StatsExportBundle bundle, String title) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] { "Section", "Key", "Value" });
        if (title != null && !title.isBlank()) {
            rows.add(new String[] { "Title", "", title });
        }
        for (Map.Entry<String, Object> section : bundle.getSections().entrySet()) {
            appendSectionCsv(rows, section.getKey(), section.getValue(), null);
        }
        return rows;
    }

    private static void appendSectionMarkdown(StringBuilder sb, String title, Object value, int level) {
        String heading = "#".repeat(Math.max(2, level));
        sb.append(heading).append(" ").append(title).append("\n");
        appendValueMarkdown(sb, value, level + 1);
        sb.append("\n");
    }

    private static void appendValueMarkdown(StringBuilder sb, Object value, int level) {
        if (value == null) {
            sb.append("- (none)\n");
            return;
        }
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                Object entryValue = entry.getValue();
                if (entryValue instanceof Map<?, ?> || entryValue instanceof List<?>) {
                    appendSectionMarkdown(sb, key, entryValue, level);
                } else {
                    sb.append("- **").append(key).append("**: ")
                            .append(entryValue == null ? "" : entryValue)
                            .append("\n");
                }
            }
            return;
        }
        if (value instanceof List<?> list) {
            for (Object item : list) {
                sb.append("- ").append(item == null ? "" : item).append("\n");
            }
            return;
        }
        sb.append("- ").append(value).append("\n");
    }

    private static void appendSectionCsv(List<String[]> rows, String section, Object value, String parentKey) {
        if (value == null) {
            rows.add(new String[] { section, keyOrEmpty(parentKey), "" });
            return;
        }
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                Object entryValue = entry.getValue();
                String compositeKey = parentKey == null ? key : parentKey + " > " + key;
                appendSectionCsv(rows, section, entryValue, compositeKey);
            }
            return;
        }
        if (value instanceof List<?> list) {
            if (list.isEmpty()) {
                rows.add(new String[] { section, keyOrEmpty(parentKey), "" });
                return;
            }
            for (Object item : list) {
                rows.add(new String[] { section, keyOrEmpty(parentKey), item == null ? "" : item.toString() });
            }
            return;
        }
        rows.add(new String[] { section, keyOrEmpty(parentKey), value.toString() });
    }

    private static String keyOrEmpty(String key) {
        return key == null ? "" : key;
    }
}
