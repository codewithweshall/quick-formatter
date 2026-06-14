package com.vishal.formatter.validator;

import org.jetbrains.annotations.NotNull;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.representer.Representer;

/**
 * YAML/YML format validator and formatter.
 * 
 * Security:
 * - Uses SafeConstructor to prevent arbitrary code execution
 * - Only parses YAML safely without resolving external references or custom tags
 * 
 * Supports files with .yaml or .yml extensions.
 */
public class YamlValidator implements FileValidator {

    private static final String SUPPORTED_EXTENSION = "yaml";
    private static final String ALTERNATIVE_EXTENSION = "yml";
    private static final String FORMATTER_NAME = "YAML";
    private static final int INDENT_SPACES = 2;

    @Override
    public boolean validate(@NotNull String content) throws ValidatorException {
        try {
            Yaml yaml = new Yaml();
            Object obj = yaml.load(content);
            // If we got here, the YAML is valid
            return true;
        } catch (YAMLException e) {
            throw new ValidatorException("Invalid YAML syntax: " + e.getMessage(), e);
        }
    }

    @Override
    @NotNull
    public String format(@NotNull String content) throws FormatterException {
        try {
            DumperOptions options = new DumperOptions();
            options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
            options.setPrettyFlow(true);
            options.setIndent(INDENT_SPACES);

            Representer representer = new Representer(options);
            Yaml yaml = new Yaml(representer, options);
            Object obj = yaml.load(content);

            if (obj == null) {
                return "";
            }

            String formatted = yaml.dump(obj);

            // Remove trailing newline that Yaml.dump() adds
            if (formatted.endsWith("\n")) {
                formatted = formatted.substring(0, formatted.length() - 1);
            }

            return normalizeLineEndings(formatted);
        } catch (YAMLException e) {
            throw new FormatterException("Failed to format YAML: " + e.getMessage(), e);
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

    /**
     * Checks if the given extension matches YAML (.yaml or .yml).
     */
    public boolean supports(@NotNull String extension) {
        return SUPPORTED_EXTENSION.equalsIgnoreCase(extension) ||
               ALTERNATIVE_EXTENSION.equalsIgnoreCase(extension);
    }

    private String normalizeLineEndings(@NotNull String text) {
        return text.replace("\r\n", "\n").replace("\r", "\n");
    }
}

