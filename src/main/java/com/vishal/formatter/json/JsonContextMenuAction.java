package com.vishal.formatter.json;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.openapi.ui.popup.PopupStep;
import com.intellij.openapi.ui.popup.util.BaseListPopupStep;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.awt.RelativePoint;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

/** Right-click context menu: generate POJO from a JSON file. */
public class JsonContextMenuAction extends AnAction {

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        Editor  editor  = event.getData(CommonDataKeys.EDITOR);
        if (project == null || editor == null) return;

        String jsonText = editor.getDocument().getText().trim();
        if (jsonText.isEmpty()) {
            Messages.showErrorDialog("JSON content is empty", "Empty Content");
            return;
        }

        JsonElement root;
        try {
            root = JsonParser.parseString(jsonText);
        } catch (JsonSyntaxException e) {
            Messages.showErrorDialog("Invalid JSON: " + e.getMessage(), "JSON Error");
            return;
        }

        List<String> languages = Arrays.asList("Java", "Kotlin");
        BaseListPopupStep<String> step = new BaseListPopupStep<>("Select Language", languages) {
            @Override
            public PopupStep<?> onChosen(String selectedValue, boolean finalChoice) {
                if (finalChoice) generateAndWrite(project, root, selectedValue);
                return FINAL_CHOICE;
            }
        };

        JBPopupFactory.getInstance()
                .createListPopup(step)
                .show(RelativePoint.getCenterOf(editor.getComponent()));
    }

    private void generateAndWrite(@NotNull Project project,
                                  @NotNull JsonElement root,
                                  @NotNull String language) {
        String className = Messages.showInputDialog(project, "Enter class name:",
                "POJO Class Name", Messages.getQuestionIcon(), "MyModel", null);
        if (className == null || className.trim().isEmpty()) return;

        String packageName = Messages.showInputDialog(project, "Enter package name:",
                "POJO Package Name", Messages.getQuestionIcon(), "com.example.model", null);
        if (packageName == null) return;

        try {
            String code = "Java".equals(language)
                    ? PojoGenerator.generateJava(root, className, packageName)
                    : PojoGenerator.generateKotlin(root, className, packageName);

            PojoFileWriter.write(project, packageName, className, code, language);
        } catch (Exception e) {
            Messages.showErrorDialog("Error generating POJO: " + e.getMessage(), "Generation Error");
        }
    }

    @Override
    public void update(@NotNull AnActionEvent event) {
        VirtualFile file = event.getData(CommonDataKeys.VIRTUAL_FILE);
        event.getPresentation().setEnabledAndVisible(file != null && file.getName().endsWith(".json"));
    }
}
