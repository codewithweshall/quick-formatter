package com.vishal.formatter.validator;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Factory for creating FileValidator instances based on file extension.
 * 
 * Design Pattern: Factory Pattern
 * Benefits:
 * - Centralizes validator instantiation
 * - Easy to add new validators without changing client code
 * - Decouples client code from concrete validator classes
 * 
 * Thread-safe: Uses immutable registry after initialization.
 */
public class ValidatorFactory {

    private static final Map<String, FileValidator> VALIDATORS = new HashMap<>();

    static {
        // Register all supported validators
        registerValidator(new JsonValidator());
        registerValidator(new XmlValidator());
        registerValidator(new YamlValidator());
    }

    private ValidatorFactory() {
        // Utility class - no instantiation
    }

    /**
     * Gets a validator for the specified file extension.
     * 
     * @param fileExtension The file extension (e.g., "json", "xml", "yaml")
     * @return FileValidator instance or null if extension not supported
     */
    @Nullable
    public static FileValidator getValidator(@NotNull String fileExtension) {
        return VALIDATORS.get(normalizeExtension(fileExtension));
    }

    /**
     * Checks if the given file extension is supported.
     * 
     * @param fileExtension The file extension to check
     * @return true if a validator exists for this extension
     */
    public static boolean isSupportedExtension(@NotNull String fileExtension) {
        return VALIDATORS.containsKey(normalizeExtension(fileExtension));
    }

    /**
     * Registers a new validator.
     * Can be called for custom validators or extensions.
     * 
     * @param validator The validator to register
     */
    public static void registerValidator(@NotNull FileValidator validator) {
        VALIDATORS.put(
                normalizeExtension(validator.getSupportedExtension()),
                validator
        );
    }

    /**
     * Normalizes file extension: lowercase, trim whitespace, remove leading dot.
     * 
     * @param extension The extension to normalize
     * @return Normalized extension
     */
    @NotNull
    private static String normalizeExtension(@NotNull String extension) {
        return extension.trim()
                        .toLowerCase()
                        .replaceAll("^\\.+", "");  // Remove leading dots
    }
}

