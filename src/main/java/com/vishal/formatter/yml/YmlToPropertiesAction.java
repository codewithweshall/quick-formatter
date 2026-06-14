package com.vishal.formatter.yml;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Converts the active YAML file to a .properties file written beside the source. */
public class YmlToPropertiesAction extends AnAction {

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);
        boolean isYaml  = file != null && isYamlFile(file.getName());
        e.getPresentation().setEnabledAndVisible(isYaml);
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project     project = e.getProject();
        Editor      editor  = e.getData(CommonDataKeys.EDITOR);
        VirtualFile file    = e.getData(CommonDataKeys.VIRTUAL_FILE);

        if (project == null || editor == null || file == null) return;

        String yamlText = editor.getDocument().getText().trim();
        if (yamlText.isEmpty()) {
            Messages.showErrorDialog(project, "YAML content is empty.", "Conversion Error");
            return;
        }

        String propertiesText;
        try {
            propertiesText = YmlPropertiesConverter.yamlToProperties(yamlText);
        } catch (Exception ex) {
            Messages.showErrorDialog(project,
                    "Failed to convert YAML:\n" + ex.getMessage(), "Conversion Error");
            return;
        }

        // Output filename: application.yml → application.properties
        String baseName  = stripYamlExtension(file.getName());
        String outName   = baseName + ".properties";
        VirtualFile dir  = file.getParent();

        if (dir == null) {
            Messages.showErrorDialog(project, "Cannot determine parent directory.", "Conversion Error");
            return;
        }

        final String content = propertiesText;
        WriteCommandAction.runWriteCommandAction(project, "Convert YAML → Properties", null, () -> {
            try {
                VirtualFile existing = dir.findChild(outName);
                VirtualFile outFile;
                if (existing != null) {
                    int choice = Messages.showYesNoDialog(project,
                            outName + " already exists. Overwrite?",
                            "File Exists", Messages.getQuestionIcon());
                    if (choice != Messages.YES) return;
                    outFile = existing;
                } else {
                    outFile = dir.createChildData(this, outName);
                }
                outFile.setBinaryContent(content.getBytes(StandardCharsets.UTF_8));
                FileEditorManager.getInstance(project).openFile(outFile, true);
                Messages.showInfoMessage(project,
                        "✅ Created " + outName, "Conversion Successful");
            } catch (IOException ex) {
                Messages.showErrorDialog(project, "IO error: " + ex.getMessage(), "Conversion Error");
            }
        });
    }

    private static boolean isYamlFile(@NotNull String name) {
        return name.endsWith(".yml") || name.endsWith(".yaml");
    }

    private static String stripYamlExtension(@NotNull String name) {
        if (name.endsWith(".yaml")) return name.substring(0, name.length() - 5);
        if (name.endsWith(".yml"))  return name.substring(0, name.length() - 4);
        return name;
    }
}
