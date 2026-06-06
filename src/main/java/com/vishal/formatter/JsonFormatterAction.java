package com.vishal.formatter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;

import static com.vishal.formatter.FormatterUtility.getErrorMessage;

/**
 * Action to format JSON content with proper indentation.
 * Converts minified JSON to pretty-printed JSON with 2-space indentation.
 * Accessible from: Tools Menu → Format JSON, Right-Click → Format JSON, Ctrl+Alt+J
 */
public class JsonFormatterAction extends AnAction {

    private static final int MAX_JSON_SIZE_MB = 10;
    private static final long MAX_JSON_SIZE_BYTES = MAX_JSON_SIZE_MB * 1024L * 1024L;

    @Override
    public void actionPerformed(AnActionEvent event) {

        Editor editor = event.getData(CommonDataKeys.EDITOR);

        // Validation: Check if editor is available
        if (editor == null) {
            Messages.showErrorDialog(
                    "No active editor found. Please open a JSON file.",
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
                    "Content is empty. Please add valid JSON content.",
                    "Empty Content"
            );
            return;
        }

        // Security check: Prevent processing extremely large files
        if (text.getBytes().length > MAX_JSON_SIZE_BYTES) {
            Messages.showErrorDialog(
                    "JSON file is too large (>" + MAX_JSON_SIZE_MB + "MB). Please reduce file size.",
                    "File Too Large"
            );
            return;
        }

        try {
            // Format and update the document
            String formatted = formatJSON(text);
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
                    "JSON formatted successfully!",
                    "Success"
            );

        } catch (JsonSyntaxException e) {
            Messages.showErrorDialog(
                    "Invalid JSON syntax: " + getErrorMessage(e),
                    "Invalid JSON"
            );
        } catch (Exception e) {
            Messages.showErrorDialog(
                    "Unexpected error: " + getErrorMessage(e),
                    "Error"
            );
        }
    }

    /**
     * Formats JSON string with proper indentation.
     * Converts minified JSON to pretty-printed format with 2-space indentation.
     *
     * @param json The raw JSON string to format
     * @return Formatted JSON string with proper indentation
     * @throws JsonSyntaxException if the JSON is invalid
     */
    private String formatJSON(String json) throws JsonSyntaxException {

        // Create Gson instance with pretty printing
        Gson gson = new GsonBuilder()
                .setPrettyPrinting()
                .serializeNulls()  // Include null values in output
                .create();

        // Parse JSON string into JsonElement (validates JSON syntax)
        JsonElement jsonElement = JsonParser.parseString(json);

        // Convert back to formatted string
        return gson.toJson(jsonElement);
    }
}