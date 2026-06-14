package com.vishal.formatter.validator;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileDocumentManagerListener;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

/**
 * Generic listener for document save events that validates and formats files.
 * 
 * Design Pattern: Observer + Strategy Pattern
 * - Observes file save events (Observer)
 * - Delegates validation/formatting to appropriate validator (Strategy)
 * 
 * SOLID Principles:
 * - Single Responsibility: Only listens for saves and orchestrates validation/formatting
 * - Dependency Inversion: Depends on FileValidator abstraction, not concrete implementations
 * 
 * Workflow:
 * 1. User saves a file
 * 2. Listener checks if file type is supported
 * 3. If supported, validates content
 * 4. If valid, auto-formats content
 * 5. Shows warning if invalid (doesn't block save)
 */
public class DocumentSaveListener implements FileDocumentManagerListener {

    private final Project project;
    private static final String TITLE_PREFIX = "Formatter - ";

    public DocumentSaveListener(@NotNull Project project) {
        this.project = project;
    }

    @Override
    public void beforeDocumentSaving(@NotNull Document document) {
        VirtualFile file = FileDocumentManager.getInstance().getFile(document);

        if (file == null || file.isDirectory()) {
            return;
        }

        String fileExtension = file.getExtension();
        if (fileExtension == null || fileExtension.isEmpty()) {
            return;
        }

        // Get the appropriate validator for this file type
        FileValidator validator = ValidatorFactory.getValidator(fileExtension);
        if (validator == null) {
            return;  // File type not supported - skip
        }

        String content = document.getText().trim();
        if (content.isEmpty()) {
            return;  // Empty file - skip
        }

        try {
            // Validate the content
            validator.validate(content);

            // If valid, format the content
            String formatted = validator.format(content);

            // Update document if content changed
            if (!formatted.equals(content)) {
                ApplicationManager.getApplication().invokeLater(() ->
                        WriteCommandAction.runWriteCommandAction(project,
                                () -> document.setText(formatted)
                        )
                );
            }

        } catch (FileValidator.ValidatorException | FileValidator.FormatterException e) {
            // Show warning but don't block save
            ApplicationManager.getApplication().invokeLater(() ->
                    Messages.showWarningDialog(
                            project,
                            "Your " + validator.getFormatterName() + " file contains errors:\n\n"
                            + extractErrorMessage(e)
                            + "\n\nThe file will be saved as-is. Please fix the errors in your next edit.",
                            TITLE_PREFIX + validator.getFormatterName() + " Syntax Error (" + file.getName() + ")"
                    )
            );
        }
    }

    @Override
    public void beforeAllDocumentsSaving() {
        // Not needed - handled per-document in beforeDocumentSaving
    }

    /**
     * Extracts a user-friendly error message from an exception.
     * Recursively traverses the cause chain if necessary.
     * 
     * @param e The exception to extract message from
     * @return Error message string
     */
    private String extractErrorMessage(@NotNull Exception e) {
        if (e.getMessage() != null && !e.getMessage().isEmpty()) {
            return e.getMessage();
        }

        if (e.getCause() instanceof Exception) {
            return extractErrorMessage((Exception) e.getCause());
        }

        return e.getClass().getSimpleName();
    }
}



