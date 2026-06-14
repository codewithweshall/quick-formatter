package com.vishal.formatter.json;

import com.intellij.openapi.fileEditor.FileDocumentManagerListener;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import com.vishal.formatter.validator.DocumentSaveListener;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Subscribes DocumentSaveListener on project startup to auto-validate JSON/XML/YAML on save. */
public class JsonValidatorStartupActivity implements ProjectActivity {

    @Nullable
    @Override
    public Object execute(@NotNull Project project,
                          @NotNull Continuation<? super Unit> continuation) {
        project.getMessageBus()
               .connect()
               .subscribe(FileDocumentManagerListener.TOPIC, new DocumentSaveListener(project));
        return null;
    }
}
