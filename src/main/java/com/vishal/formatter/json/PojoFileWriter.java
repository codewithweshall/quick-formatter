package com.vishal.formatter.json;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ModuleRootManager;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Writes a generated POJO as a real .java/.kt file inside the project source root. */
public final class PojoFileWriter {

    private PojoFileWriter() {}

    public static void write(@NotNull Project project,
                             @NotNull String packageName,
                             @NotNull String className,
                             @NotNull String sourceCode,
                             @NotNull String language) {

        String extension = "Kotlin".equalsIgnoreCase(language) ? ".kt" : ".java";
        String fileName  = className + extension;

        VirtualFile sourceRoot = findFirstSourceRoot(project);
        if (sourceRoot == null) {
            ApplicationManager.getApplication().invokeLater(() ->
                    Messages.showErrorDialog(project,
                            "No source root found. Configure one in Project Structure (Ctrl+Alt+Shift+S).",
                            "No Source Root Found"));
            return;
        }

        WriteCommandAction.runWriteCommandAction(project, "Generate POJO: " + className, null, () -> {
            try {
                String packagePath = packageName.replace('.', '/');
                VirtualFile packageDir = VfsUtil.createDirectoryIfMissing(sourceRoot, packagePath);

                if (packageDir == null) {
                    showWriteError(project, "Failed to create package directory: " + packagePath);
                    return;
                }

                VirtualFile existing = packageDir.findChild(fileName);
                if (existing != null) {
                    boolean[] overwrite = {false};
                    ApplicationManager.getApplication().invokeAndWait(() -> {
                        int choice = Messages.showYesNoDialog(project,
                                fileName + " already exists. Overwrite?",
                                "File Already Exists", Messages.getQuestionIcon());
                        overwrite[0] = (choice == Messages.YES);
                    });
                    if (!overwrite[0]) return;
                    existing.setBinaryContent(sourceCode.getBytes(StandardCharsets.UTF_8));
                    openInEditor(project, existing);
                    notifySuccess(project, fileName, packagePath);
                    return;
                }

                VirtualFile newFile = packageDir.createChildData(PojoFileWriter.class, fileName);
                newFile.setBinaryContent(sourceCode.getBytes(StandardCharsets.UTF_8));
                openInEditor(project, newFile);
                notifySuccess(project, fileName, packagePath);

            } catch (IOException e) {
                showWriteError(project, "IO error: " + e.getMessage());
            }
        });
    }

    @Nullable
    private static VirtualFile findFirstSourceRoot(@NotNull Project project) {
        for (Module module : ModuleManager.getInstance(project).getModules()) {
            ModuleRootManager rm = ModuleRootManager.getInstance(module);
            for (VirtualFile root : rm.getSourceRoots(false)) {
                if (root.isDirectory()) return root;
            }
            for (VirtualFile root : rm.getSourceRoots(true)) {
                if (root.isDirectory()) return root;
            }
        }
        return null;
    }

    private static void openInEditor(@NotNull Project project, @NotNull VirtualFile file) {
        ApplicationManager.getApplication().invokeLater(() ->
                FileEditorManager.getInstance(project).openFile(file, true));
    }

    private static void notifySuccess(@NotNull Project project, @NotNull String fileName,
                                      @NotNull String packagePath) {
        ApplicationManager.getApplication().invokeLater(() ->
                Messages.showInfoMessage(project,
                        "✅ " + fileName + " created in " + packagePath, "POJO Generated"));
    }

    private static void showWriteError(@NotNull Project project, @NotNull String detail) {
        ApplicationManager.getApplication().invokeLater(() ->
                Messages.showErrorDialog(project, detail, "POJO Write Failed"));
    }
}
