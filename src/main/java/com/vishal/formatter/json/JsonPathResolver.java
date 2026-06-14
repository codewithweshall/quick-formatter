package com.vishal.formatter.json;

import com.google.gson.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** Resolves a dot-notation JSON path from a raw caret offset in document text. */
public final class JsonPathResolver {

    private JsonPathResolver() {}

    // ── Result type ───────────────────────────────────────────────────────────

    public static final class PathInfo {
        /** Full dot-notation path, e.g. "address.country.state" */
        public final String       fullPath;
        /** Ancestor paths ordered shallowest first. */
        public final List<String> ancestors;
        /** Every descendant path beneath the selected node. */
        public final List<String> descendants;
        /** Gson element at the selected node; null when unresolvable. */
        @Nullable public final JsonElement selectedElement;

        public PathInfo(@NotNull  String       fullPath,
                        @NotNull  List<String> ancestors,
                        @NotNull  List<String> descendants,
                        @Nullable JsonElement  selectedElement) {
            this.fullPath        = fullPath;
            this.ancestors       = ancestors;
            this.descendants     = descendants;
            this.selectedElement = selectedElement;
        }

        public boolean isEmpty() {
            return fullPath == null || fullPath.isEmpty();
        }
    }

    // ── Public entry point ────────────────────────────────────────────────────

    @Nullable
    public static PathInfo resolve(@NotNull String jsonText, int caretOffset) {
        JsonElement root = tryParse(jsonText);
        if (root == null || (!root.isJsonObject() && !root.isJsonArray())) return null;

        List<String> pathSegments = scanPathSegments(jsonText, caretOffset);
        if (pathSegments.isEmpty()) return null;

        String fullPath = buildDotPath(pathSegments);

        List<String> ancestors = new ArrayList<>();
        for (int i = 1; i < pathSegments.size(); i++) {
            ancestors.add(buildDotPath(pathSegments.subList(0, i)));
        }

        JsonElement selectedEl = navigateTo(root, pathSegments);

        List<String> descendants = new ArrayList<>();
        if (selectedEl != null && (selectedEl.isJsonObject() || selectedEl.isJsonArray())) {
            collectDescendants(selectedEl, fullPath, descendants);
        }

        return new PathInfo(fullPath, ancestors, descendants, selectedEl);
    }

    // ── Text-level scanner ────────────────────────────────────────────────────

    /**
     * Walks the raw text up to caretOffset maintaining a Frame stack.
     * The top frame's currentKey is the field the caret sits inside.
     */
    @NotNull
    private static List<String> scanPathSegments(@NotNull String text, int caretOffset) {
        Deque<Frame> stack = new ArrayDeque<>();
        int i   = 0;
        int len = Math.min(caretOffset, text.length());

        while (i < len) {
            char c = text.charAt(i);

            if (c == '{') {
                stack.push(new Frame(FrameType.OBJECT));
                i++;
            } else if (c == '[') {
                Frame f = new Frame(FrameType.ARRAY);
                f.currentKey = "0";
                stack.push(f);
                i++;
            } else if (c == '}' || c == ']') {
                if (!stack.isEmpty()) stack.pop();
                i++;
            } else if (c == ',') {
                if (!stack.isEmpty()) {
                    Frame top = stack.peek();
                    if (top.type == FrameType.OBJECT) {
                        top.expectingKey = true;
                        top.currentKey   = null;
                    } else {
                        top.arrayIndex++;
                        top.currentKey = String.valueOf(top.arrayIndex);
                    }
                }
                i++;
            } else if (c == ':') {
                if (!stack.isEmpty()) stack.peek().expectingKey = false;
                i++;
            } else if (c == '"') {
                int closeQuote = findClosingQuote(text, i + 1);
                String token   = text.substring(i + 1, closeQuote);
                if (!stack.isEmpty()) {
                    Frame top = stack.peek();
                    if (top.type == FrameType.OBJECT && top.expectingKey) {
                        top.currentKey   = token;
                        top.expectingKey = false;
                    }
                }
                i = closeQuote + 1;
            } else {
                i++;
            }
        }

        // Reverse stack so index 0 = outermost; collect each frame's currentKey
        List<Frame>  frames   = new ArrayList<>(stack);
        Collections.reverse(frames);
        List<String> segments = new ArrayList<>();
        for (Frame frame : frames) {
            if (frame.currentKey != null && !frame.currentKey.isEmpty()) {
                segments.add(frame.currentKey);
            }
        }
        return segments;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static int findClosingQuote(@NotNull String text, int start) {
        int i = start;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\\')      { i += 2; }
            else if (c == '"')  { return i; }
            else                { i++; }
        }
        return text.length();
    }

    @NotNull
    private static String buildDotPath(@NotNull List<String> segments) {
        return String.join(".", segments);
    }

    @Nullable
    private static JsonElement navigateTo(@NotNull JsonElement root,
                                          @NotNull List<String> segments) {
        JsonElement current = root;
        for (String segment : segments) {
            if (current == null) return null;
            if (current.isJsonObject()) {
                current = current.getAsJsonObject().get(segment);
            } else if (current.isJsonArray()) {
                try {
                    int idx = Integer.parseInt(segment);
                    JsonArray arr = current.getAsJsonArray();
                    current = (idx >= 0 && idx < arr.size()) ? arr.get(idx) : null;
                } catch (NumberFormatException e) {
                    return null;
                }
            } else {
                return null;
            }
        }
        return current;
    }

    private static void collectDescendants(@NotNull JsonElement element,
                                           @NotNull String currentPath,
                                           @NotNull List<String> result) {
        if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                String childPath = currentPath + "." + entry.getKey();
                result.add(childPath);
                collectDescendants(entry.getValue(), childPath, result);
            }
        } else if (element.isJsonArray()) {
            JsonArray arr = element.getAsJsonArray();
            for (int idx = 0; idx < arr.size(); idx++) {
                String childPath = currentPath + "[" + idx + "]";
                result.add(childPath);
                collectDescendants(arr.get(idx), childPath, result);
            }
        }
    }

    @Nullable
    private static JsonElement tryParse(@NotNull String json) {
        try { return JsonParser.parseString(json); }
        catch (JsonSyntaxException e) { return null; }
    }

    // ── Stack frame ───────────────────────────────────────────────────────────

    private enum FrameType { OBJECT, ARRAY }

    private static final class Frame {
        final FrameType type;
        String  currentKey;
        boolean expectingKey;
        int     arrayIndex = 0;

        Frame(FrameType type) {
            this.type         = type;
            this.expectingKey = (type == FrameType.OBJECT);
        }
    }
}
