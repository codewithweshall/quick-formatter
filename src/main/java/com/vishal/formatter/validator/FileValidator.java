package com.vishal.formatter.validator;

import org.jetbrains.annotations.NotNull;

/**
 * Abstract validator for different file formats.
 * 
 * Implements Strategy pattern: Each file format has its own validator implementation.
 * Follows SOLID principles:
 * - Single Responsibility: Only validates and formats a specific file type
 * - Open/Closed: Open for extension (new validators), closed for modification
 * - Liskov Substitution: All validators can be used interchangeably
 * - Dependency Inversion: Classes depend on this abstraction, not concrete validators
 */
public interface FileValidator {

    /**
     * Validates the file content for syntax errors.
     * 
     * @param content The file content to validate
     * @return true if content is valid, false otherwise
     * @throws ValidatorException if validation fails with error details
     */
    boolean validate(@NotNull String content) throws ValidatorException;

    /**
     * Formats the file content with proper indentation and structure.
     * Should only be called after validation passes.
     * 
     * @param content The file content to format
     * @return Formatted content
     * @throws FormatterException if formatting fails
     */
    @NotNull
    String format(@NotNull String content) throws FormatterException;

    /**
     * Returns the file extension this validator handles (e.g., "json", "xml", "yaml").
     * Used by ValidatorFactory to select the appropriate validator.
     * 
     * @return file extension in lowercase without the dot
     */
    @NotNull
    String getSupportedExtension();

    /**
     * Returns a human-readable name for this validator (e.g., "JSON", "XML", "YAML").
     * Used in error/info messages.
     * 
     * @return validator name
     */
    @NotNull
    String getFormatterName();

    /**
     * Exception class for validation errors
     */
    class ValidatorException extends Exception {
        public ValidatorException(String message) {
            super(message);
        }

        public ValidatorException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Exception class for formatting errors
     */
    class FormatterException extends Exception {
        public FormatterException(String message) {
            super(message);
        }

        public FormatterException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}

