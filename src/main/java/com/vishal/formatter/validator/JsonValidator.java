package com.vishal.formatter.validator;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import org.jetbrains.annotations.NotNull;

/**
 * JSON format validator and formatter.
 * Thread-safe: Gson instances are thread-safe.
 */
public class JsonValidator implements FileValidator {

    private static final String SUPPORTED_EXTENSION = "json";
    private static final String FORMATTER_NAME = "JSON";

    @Override
    public boolean validate(@NotNull String content) throws ValidatorException {
        try {
            JsonParser.parseString(content);
            return true;
        } catch (JsonSyntaxException e) {
            throw new ValidatorException("Invalid JSON syntax: " + e.getMessage(), e);
        }
    }

    @Override
    @NotNull
    public String format(@NotNull String content) throws FormatterException {
        try {
            JsonElement parsed = JsonParser.parseString(content);
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            String formatted = gson.toJson(parsed);
            return normalizeLineEndings(formatted);
        } catch (JsonSyntaxException e) {
            throw new FormatterException("Failed to format JSON: " + e.getMessage(), e);
        }
    }

    @Override
    @NotNull
    public String getSupportedExtension() {
        return SUPPORTED_EXTENSION;
    }

    @Override
    @NotNull
    public String getFormatterName() {
        return FORMATTER_NAME;
    }

    private String normalizeLineEndings(@NotNull String text) {
        return text.replace("\r\n", "\n").replace("\r", "\n");
    }
}

