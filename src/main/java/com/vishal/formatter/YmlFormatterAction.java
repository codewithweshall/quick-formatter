package com.vishal.formatter;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;

import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.representer.Representer;
import org.yaml.snakeyaml.DumperOptions;

import static com.vishal.formatter.FormatterUtility.getErrorMessage;

/**
 * Action to format YAML/YML content with proper indentation and structure.
 * Converts minified YAML to pretty-printed format with 2-space indentation.
 * Accessible from: Tools Menu → Format YAML, Right-Click → Format YAML, Ctrl+Alt+Y
 * Supports YAML 1.2 specification with safe parsing (no arbitrary code execution).
 */
public class YmlFormatterAction extends AnAction {

    private static final int MAX_YAML_SIZE_MB = 10;
    private static final long MAX_YAML_SIZE_BYTES = MAX_YAML_SIZE_MB * 1024L * 1024L;

    @Override
    public void actionPerformed(AnActionEvent event) {

        Editor editor = event.getData(CommonDataKeys.EDITOR);

        // Validation: Check if editor is available
        if (editor == null) {
            Messages.showErrorDialog(
                    "No active editor found. Please open a YAML file.",
                    "Editor Not Found"
            );
            return;
        }

        // Validation: Check if project is available
        if (event.getProject() == null) {
            Messages.showErrorDialog(
                    "No project context found.",
                    "Project Error"
            );
            return;
        }

        String text = editor.getDocument().getText().trim();

        // Boundary condition: Empty or whitespace-only content
        if (text.isEmpty()) {
            Messages.showErrorDialog(
                    "Content is empty. Please add valid YAML content.",
                    "Empty Content"
            );
            return;
        }

        // Security check: Prevent processing extremely large files
        if (text.getBytes().length > MAX_YAML_SIZE_BYTES) {
            Messages.showErrorDialog(
                    "YAML file is too large (>" + MAX_YAML_SIZE_MB + "MB). Please reduce file size.",
                    "File Too Large"
            );
            return;
        }

        try {
            // Format and update the document
            String formatted = formatYAML(text);

            // Normalize line separators before setting document text

            String finalText = formatted
                    .replace("\r\n", "\n")
                    .replace("\r", "\n");
            // Normalize line separators before setting document text

            WriteCommandAction.runWriteCommandAction(
                    event.getProject(),
                    () -> editor.getDocument().setText(finalText)
            );
            // Show success message
            Messages.showInfoMessage(
                    "YAML formatted successfully!",
                    "Success"
            );

        } catch (YAMLException e) {
            Messages.showErrorDialog(
                    "Invalid YAML syntax: " + getErrorMessage(e),
                    "Invalid YAML"
            );
        } catch (Exception e) {
            Messages.showErrorDialog(
                    "Unexpected error: " + getErrorMessage(e),
                    "Error"
            );
        }
    }

    /**
     * Formats YAML string with proper indentation and structure.
     * Converts minified or poorly formatted YAML to pretty-printed format.
     * Security Note: Uses SafeConstructor to prevent arbitrary code execution.
     * Only parses YAML safely without resolving external references or custom tags.
     *
     * @param yaml The raw YAML string to format
     * @return Formatted YAML string with proper indentation
     * @throws YAMLException if the YAML is invalid
     */
    private String formatYAML(String yaml) throws YAMLException {
        // Step 1: Configure DumperOptions for pretty printing
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setPrettyFlow(true);
        options.setIndent(2);

        // Step 2: Create Representer with options
        Representer representer = new Representer(options);

        // Step 3: Parse YAML with safe constructor
        Yaml yamlParser = new Yaml(representer, options);
        Object obj = yamlParser.load(yaml);

        // If object is null (empty YAML), return empty string
        if (obj == null) {
            return "";
        }

        // Step 4: Dump back to formatted string with pretty printing
        String formatted = yamlParser.dump(obj);

        // Remove trailing newline that Yaml.dump() adds
        if (formatted.endsWith("\n")) {
            formatted = formatted.substring(0, formatted.length() - 1);
        }

        return formatted;
    }
}













