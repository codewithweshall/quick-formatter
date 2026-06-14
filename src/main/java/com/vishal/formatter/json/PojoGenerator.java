package com.vishal.formatter.json;

import com.google.gson.*;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/** Converts a JsonElement into Java or Kotlin POJO source with Gson @SerializedName annotations. */
public final class PojoGenerator {

    private PojoGenerator() {}

    // ── Public entry points ───────────────────────────────────────────────────

    public static String generateJava(@NotNull JsonElement root,
                                      @NotNull String className,
                                      @NotNull String packageName) {
        className   = sanitizeClassName(className.trim().isEmpty()   ? "MyModel"           : className.trim());
        packageName = packageName.trim().isEmpty() ? "com.example.model" : packageName.trim();

        ClassDef rootClass = new ClassDef();
        buildClassDef(root, capitalize(className), rootClass);

        if (rootClass.name == null) {
            return "// Error: could not generate class from provided JSON";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(packageName).append(";\n\n");
        sb.append("import com.google.gson.annotations.SerializedName;\n");
        sb.append("import java.util.List;\n");
        sb.append("import java.util.Objects;\n\n");

        appendJavaClass(sb, rootClass, 0);

        return sb.toString().trim();
    }

    public static String generateKotlin(@NotNull JsonElement root,
                                        @NotNull String className,
                                        @NotNull String packageName) {
        className   = sanitizeClassName(className.trim().isEmpty()   ? "MyModel"           : className.trim());
        packageName = packageName.trim().isEmpty() ? "com.example.model" : packageName.trim();

        ClassDef rootClass = new ClassDef();
        buildClassDef(root, capitalize(className), rootClass);

        if (rootClass.name == null) {
            return "// Error: could not generate class from provided JSON";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(packageName).append("\n\n");
        sb.append("import com.google.gson.annotations.SerializedName\n\n");

        appendKotlinClass(sb, rootClass, 0);

        return sb.toString().trim();
    }

    // ── Java renderer ─────────────────────────────────────────────────────────

    private static void appendJavaClass(StringBuilder sb, ClassDef cls, int depth) {
        String pad  = "    ".repeat(depth);
        String pad1 = "    ".repeat(depth + 1);
        String pad2 = "    ".repeat(depth + 2);

        if (depth == 0) {
            sb.append(pad).append("public class ").append(cls.name).append(" {\n\n");
        } else {
            sb.append(pad).append("public static class ").append(cls.name).append(" {\n\n");
        }

        // Fields
        for (FieldDef f : cls.fields) {
            sb.append(pad1).append("@SerializedName(\"").append(f.jsonKey).append("\")\n");
            sb.append(pad1).append("private ").append(f.javaType).append(" ").append(f.fieldName).append(";\n\n");
        }

        // No-arg constructor
        sb.append(pad1).append("public ").append(cls.name).append("() {}\n\n");

        // All-arg constructor
        if (!cls.fields.isEmpty()) {
            sb.append(pad1).append("public ").append(cls.name).append("(\n");
            for (int i = 0; i < cls.fields.size(); i++) {
                FieldDef f = cls.fields.get(i);
                sb.append(pad2).append(f.javaType).append(" ").append(f.fieldName);
                sb.append(i < cls.fields.size() - 1 ? ",\n" : "\n");
            }
            sb.append(pad1).append(") {\n");
            for (FieldDef f : cls.fields) {
                sb.append(pad2).append("this.").append(f.fieldName).append(" = ").append(f.fieldName).append(";\n");
            }
            sb.append(pad1).append("}\n\n");
        }

        // Getters & setters
        for (FieldDef f : cls.fields) {
            String cap = capitalize(f.fieldName);
            sb.append(pad1).append("public ").append(f.javaType).append(" get").append(cap).append("() {\n");
            sb.append(pad2).append("return this.").append(f.fieldName).append(";\n");
            sb.append(pad1).append("}\n\n");

            sb.append(pad1).append("public void set").append(cap).append("(").append(f.javaType).append(" ").append(f.fieldName).append(") {\n");
            sb.append(pad2).append("this.").append(f.fieldName).append(" = ").append(f.fieldName).append(";\n");
            sb.append(pad1).append("}\n\n");
        }

        // equals / hashCode
        if (!cls.fields.isEmpty()) {
            sb.append(pad1).append("@Override\n");
            sb.append(pad1).append("public boolean equals(Object o) {\n");
            sb.append(pad2).append("if (this == o) return true;\n");
            sb.append(pad2).append("if (o == null || getClass() != o.getClass()) return false;\n");
            sb.append(pad2).append(cls.name).append(" that = (").append(cls.name).append(") o;\n");
            for (FieldDef f : cls.fields) {
                sb.append(pad2).append("if (!Objects.equals(").append(f.fieldName).append(", that.").append(f.fieldName).append(")) return false;\n");
            }
            sb.append(pad2).append("return true;\n");
            sb.append(pad1).append("}\n\n");

            sb.append(pad1).append("@Override\n");
            sb.append(pad1).append("public int hashCode() {\n");
            sb.append(pad2).append("return Objects.hash(");
            for (int i = 0; i < cls.fields.size(); i++) {
                sb.append(cls.fields.get(i).fieldName);
                if (i < cls.fields.size() - 1) sb.append(", ");
            }
            sb.append(");\n");
            sb.append(pad1).append("}\n\n");
        }

        // toString
        sb.append(pad1).append("@Override\n");
        sb.append(pad1).append("public String toString() {\n");
        sb.append(pad2).append("return \"").append(cls.name).append("{\"");
        for (int i = 0; i < cls.fields.size(); i++) {
            FieldDef f = cls.fields.get(i);
            sb.append(" +\n").append(pad2).append("  \"").append(i == 0 ? "" : ", ").append(f.fieldName).append("=\" + ").append(f.fieldName);
        }
        sb.append(" +\n").append(pad2).append("  '}';\n");
        sb.append(pad1).append("}\n\n");

        // Nested inner classes — rendered INSIDE the outer braces
        for (ClassDef nested : cls.nestedClasses) {
            appendJavaClass(sb, nested, depth + 1);
        }

        sb.append(pad).append("}\n\n");
    }

    // ── Kotlin renderer ───────────────────────────────────────────────────────

    private static void appendKotlinClass(StringBuilder sb, ClassDef cls, int depth) {
        String pad  = "    ".repeat(depth);
        String pad1 = "    ".repeat(depth + 1);

        sb.append(pad).append("data class ").append(cls.name).append("(\n");
        for (int i = 0; i < cls.fields.size(); i++) {
            FieldDef f = cls.fields.get(i);
            sb.append(pad1).append("@SerializedName(\"").append(f.jsonKey).append("\")\n");
            sb.append(pad1).append("val ").append(f.fieldName).append(": ").append(f.kotlinType);
            sb.append(i < cls.fields.size() - 1 ? "," : "");
            sb.append("\n");
        }
        sb.append(pad).append(")");

        if (!cls.nestedClasses.isEmpty()) {
            sb.append(" {\n\n");
            for (ClassDef nested : cls.nestedClasses) {
                appendKotlinClass(sb, nested, depth + 1);
            }
            sb.append(pad).append("}");
        }

        sb.append("\n\n");
    }

    // ── Class definition builder (recursive, tree-based) ──────────────────────

    /** Populates {@code out} with name, fields, and nested ClassDefs from {@code element}. */
    private static void buildClassDef(@NotNull JsonElement element,
                                      @NotNull String className,
                                      @NotNull ClassDef out) {
        JsonObject obj;
        if (element.isJsonObject()) {
            obj = element.getAsJsonObject();
        } else if (element.isJsonArray() && element.getAsJsonArray().size() > 0
                && element.getAsJsonArray().get(0).isJsonObject()) {
            obj = element.getAsJsonArray().get(0).getAsJsonObject();
        } else {
            return;
        }

        out.name = className;

        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            String      key = entry.getKey();
            JsonElement val = entry.getValue();
            FieldDef    f   = new FieldDef();
            f.jsonKey   = key;
            f.fieldName = toCamelCase(key);

            if (val.isJsonObject()) {
                String nestedName = capitalize(f.fieldName);
                f.javaType   = nestedName;
                f.kotlinType = nestedName;
                ClassDef nested = new ClassDef();
                buildClassDef(val, nestedName, nested);
                if (nested.name != null) out.nestedClasses.add(nested);

            } else if (val.isJsonArray()) {
                JsonArray arr = val.getAsJsonArray();
                if (arr.size() > 0 && arr.get(0).isJsonObject()) {
                    String nestedName = capitalize(f.fieldName);
                    f.javaType   = "List<" + nestedName + ">";
                    f.kotlinType = "List<" + nestedName + ">";
                    ClassDef nested = new ClassDef();
                    buildClassDef(arr, nestedName, nested);
                    if (nested.name != null) out.nestedClasses.add(nested);
                } else {
                    String itemJava = arr.size() > 0 ? inferJavaType(arr.get(0)) : "Object";
                    f.javaType   = "List<" + boxed(itemJava) + ">";
                    f.kotlinType = "List<" + toKotlinType(itemJava) + ">";
                }

            } else if (val.isJsonNull()) {
                f.javaType   = "Object";
                f.kotlinType = "Any?";

            } else {
                f.javaType   = inferJavaType(val);
                f.kotlinType = toKotlinType(f.javaType);
            }

            out.fields.add(f);
        }
    }

    // ── Internal model ────────────────────────────────────────────────────────

    private static final class FieldDef {
        String jsonKey;
        String fieldName;
        String javaType;
        String kotlinType;
    }

    private static final class ClassDef {
        String         name;
        List<FieldDef> fields        = new ArrayList<>();
        List<ClassDef> nestedClasses = new ArrayList<>();
    }

    // ── Type inference ────────────────────────────────────────────────────────

    private static String inferJavaType(@NotNull JsonElement el) {
        if (!el.isJsonPrimitive()) return "Object";
        JsonPrimitive p = el.getAsJsonPrimitive();
        if (p.isBoolean()) return "boolean";
        if (p.isString())  return "String";
        if (p.isNumber()) {
            double d = p.getAsDouble();
            return (d == Math.floor(d) && !Double.isInfinite(d)) ? "int" : "double";
        }
        return "Object";
    }

    private static String toKotlinType(@NotNull String javaType) {
        switch (javaType) {
            case "int":     return "Int";
            case "double":  return "Double";
            case "boolean": return "Boolean";
            case "String":  return "String";
            default:        return javaType;
        }
    }

    private static String boxed(@NotNull String javaType) {
        switch (javaType) {
            case "int":     return "Integer";
            case "double":  return "Double";
            case "boolean": return "Boolean";
            default:        return javaType;
        }
    }

    // ── String utilities ──────────────────────────────────────────────────────

    static String sanitizeClassName(@NotNull String name) {
        if (name.isEmpty()) return "Model";
        String s = name.replaceAll("[^a-zA-Z0-9_]", "");
        if (s.isEmpty()) return "Model";
        return s.matches("^[0-9].*") ? "_" + s : s;
    }

    static String toCamelCase(@NotNull String key) {
        if (key.isEmpty()) return key;
        String[] parts = key.split("[_\\-\\s]+");
        StringBuilder sb = new StringBuilder(parts[0].toLowerCase());
        for (int i = 1; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
                sb.append(Character.toUpperCase(parts[i].charAt(0)));
                sb.append(parts[i].substring(1).toLowerCase());
            }
        }
        return sb.toString();
    }

    static String capitalize(@NotNull String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
