package com.vishal.formatter.json;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ConcurrentHashMap;

/** Creates and manages one JsonExplorerPanel per project. */
public class JsonExplorerToolWindowFactory implements ToolWindowFactory {

    public static final String TOOL_WINDOW_ID = "JSON Explorer";

    private static final ConcurrentHashMap<Project, JsonExplorerPanel> PANELS =
            new ConcurrentHashMap<>();

    @Override
    public void createToolWindowContent(@NotNull Project project,
                                        @NotNull ToolWindow toolWindow) {
        JsonExplorerPanel panel = new JsonExplorerPanel(project);
        PANELS.put(project, panel);

        Content content = ContentFactory.getInstance()
                .createContent(panel.getRoot(), "", false);
        toolWindow.getContentManager().addContent(content);

        Disposer.register(toolWindow.getDisposable(), () -> PANELS.remove(project));
    }

    /** Returns the live panel for the given project, or null if not yet opened. */
    public static JsonExplorerPanel getPanel(@NotNull Project project) {
        return PANELS.get(project);
    }
}
