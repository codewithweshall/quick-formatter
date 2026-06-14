package com.vishal.formatter.json;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.event.CaretEvent;
import com.intellij.openapi.editor.event.CaretListener;
import com.intellij.openapi.editor.event.EditorFactoryEvent;
import com.intellij.openapi.editor.event.EditorFactoryListener;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class JsonCaretEditorFactoryListener implements EditorFactoryListener {

    @Override
    public void editorCreated(@NotNull EditorFactoryEvent event) {
        Editor editor = event.getEditor();
        editor.getCaretModel().addCaretListener(new CaretListener() {
            @Override
            public void caretPositionChanged(@NotNull CaretEvent e) {
                // caretPositionChanged fires on the EDT — immediately hand off
                // to a pooled thread so JSON parsing never blocks the UI.
                ApplicationManager.getApplication()
                        .executeOnPooledThread(() -> handleCaretMove(editor));
            }
        });
    }

    private void handleCaretMove(@NotNull Editor editor) {
        Project project = editor.getProject();
        if (project == null || project.isDisposed()) return;

        // Document reads off the EDT must be inside a read action.
        final String[]      content      = new String[1];
        final int[]         caretOffset  = new int[1];
        final VirtualFile[] virtualFile  = new VirtualFile[1];

        ApplicationManager.getApplication().runReadAction(() -> {
            virtualFile[0]  = FileDocumentManager.getInstance().getFile(editor.getDocument());
            content[0]      = editor.getDocument().getText();
            caretOffset[0]  = editor.getCaretModel().getOffset();
        });

        if (virtualFile[0] == null || !"json".equalsIgnoreCase(virtualFile[0].getExtension())) return;

        // Heavy JSON parse runs here on the pooled thread, never on the EDT.
        JsonPathResolver.PathInfo pathInfo = JsonPathResolver.resolve(content[0], caretOffset[0]);
        if (pathInfo == null || pathInfo.isEmpty()) return;

        JsonPathResolver.PathInfo focused = buildFocusedView(pathInfo);

        JsonExplorerPanel panel = JsonExplorerToolWindowFactory.getPanel(project);
        if (panel != null) {
            // updatePathInfo internally calls invokeLater to touch Swing on EDT.
            panel.updatePathInfo(focused);
        }
    }

    @NotNull
    private static JsonPathResolver.PathInfo buildFocusedView(
            @NotNull JsonPathResolver.PathInfo pathInfo) {

        List<String> all = pathInfo.ancestors;
        List<String> focusedAncestors = all.size() <= 5
                ? new ArrayList<>(all)
                : new ArrayList<>(all.subList(all.size() - 5, all.size()));

        List<String> directChildren = new ArrayList<>();
        for (String desc : pathInfo.descendants) {
            if (isDirectChild(pathInfo.fullPath, desc)) {
                directChildren.add(desc);
            }
        }

        return new JsonPathResolver.PathInfo(
                pathInfo.fullPath,
                Collections.unmodifiableList(focusedAncestors),
                Collections.unmodifiableList(directChildren),
                pathInfo.selectedElement
        );
    }

    private static boolean isDirectChild(@NotNull String parent, @NotNull String candidate) {
        if (parent.isEmpty()) {
            return !candidate.contains(".") && !candidate.contains("[");
        }
        String suffix;
        if (candidate.startsWith(parent + ".")) {
            suffix = candidate.substring(parent.length() + 1);
        } else if (candidate.startsWith(parent + "[")) {
            suffix = candidate.substring(parent.length() + 1);
        } else {
            return false;
        }
        return !suffix.contains(".") && !suffix.contains("[");
    }
}
