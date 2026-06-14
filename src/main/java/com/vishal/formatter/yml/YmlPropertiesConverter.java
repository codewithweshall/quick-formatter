package com.vishal.formatter.yml;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.representer.Representer;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * Converts between YAML and .properties formats.
 * YAML nested keys   → flattened dot-notation properties
 * Dot-notation props → nested YAML structure
 */
public final class YmlPropertiesConverter {

    private YmlPropertiesConverter() {}

    // ── YAML → .properties ───────────────────────────────────────────────────

    @NotNull
    public static String yamlToProperties(@NotNull String yamlText) {
        Yaml yaml = new Yaml();
        Object parsed = yaml.load(yamlText);

        if (parsed == null) return "";
        if (!(parsed instanceof Map)) {
            throw new IllegalArgumentException("YAML root must be a mapping (key: value) to convert to .properties");
        }

        List<String> lines = new ArrayList<>();
        @SuppressWarnings("unchecked")
        Map<String, Object> root = (Map<String, Object>) parsed;
        flattenMap(root, "", lines);

        return String.join("\n", lines);
    }

    /** Recursively flattens a nested map into dot-notation key=value lines. */
    @SuppressWarnings("unchecked")
    private static void flattenMap(Map<String, Object> map, String prefix, List<String> out) {
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            Object val = entry.getValue();

            if (val instanceof Map) {
                flattenMap((Map<String, Object>) val, key, out);
            } else if (val instanceof List) {
                flattenList((List<Object>) val, key, out);
            } else {
                out.add(key + "=" + escapePropertyValue(val == null ? "" : val.toString()));
            }
        }
    }

    /** Flattens a YAML list using [index] notation. */
    @SuppressWarnings("unchecked")
    private static void flattenList(List<Object> list, String prefix, List<String> out) {
        for (int i = 0; i < list.size(); i++) {
            Object item = list.get(i);
            String key  = prefix + "[" + i + "]";
            if (item instanceof Map) {
                flattenMap((Map<String, Object>) item, key, out);
            } else if (item instanceof List) {
                flattenList((List<Object>) item, key, out);
            } else {
                out.add(key + "=" + escapePropertyValue(item == null ? "" : item.toString()));
            }
        }
    }

    // ── .properties → YAML ───────────────────────────────────────────────────

    @NotNull
    public static String propertiesToYaml(@NotNull String propertiesText) {
        Map<String, Object> root = new LinkedHashMap<>();

        for (String raw : propertiesText.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) continue;

            int eq = line.indexOf('=');
            if (eq < 0) continue;

            String key = line.substring(0, eq).trim();
            String val = unescapePropertyValue(line.substring(eq + 1).trim());

            insertIntoMap(root, key, val);
        }

        DumperOptions opts = new DumperOptions();
        opts.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        opts.setPrettyFlow(true);
        opts.setIndent(2);

        Representer representer = new Representer(opts);
        Yaml yaml = new Yaml(representer, opts);
        String out = yaml.dump(root);

        // SnakeYAML appends a trailing newline — strip it
        return out.endsWith("\n") ? out.substring(0, out.length() - 1) : out;
    }

    /**
     * Inserts a dot-notation key and its value into a nested map structure.
     * "server.port=8080" → {server: {port: "8080"}}
     */
    @SuppressWarnings("unchecked")
    private static void insertIntoMap(Map<String, Object> map, String dotKey, String value) {
        String[] parts = dotKey.split("\\.");
        Map<String, Object> current = map;

        for (int i = 0; i < parts.length - 1; i++) {
            current = (Map<String, Object>) current.computeIfAbsent(
                    parts[i], k -> new LinkedHashMap<String, Object>());
        }

        String leaf = parts[parts.length - 1];
        // Try to preserve number/boolean types
        current.put(leaf, parseValue(value));
    }

    // ── Type helpers ──────────────────────────────────────────────────────────

    private static Object parseValue(@NotNull String val) {
        if ("true".equalsIgnoreCase(val))  return true;
        if ("false".equalsIgnoreCase(val)) return false;
        try { return Integer.parseInt(val); }   catch (NumberFormatException ignored) {}
        try { return Double.parseDouble(val); }  catch (NumberFormatException ignored) {}
        return val;
    }

    /** Escapes special characters in a .properties value. */
    private static String escapePropertyValue(@NotNull String val) {
        return val.replace("\\", "\\\\")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }

    /** Unescapes a .properties value. */
    private static String unescapePropertyValue(@NotNull String val) {
        return val.replace("\\n",  "\n")
                  .replace("\\r",  "\r")
                  .replace("\\t",  "\t")
                  .replace("\\\\", "\\");
    }
}
