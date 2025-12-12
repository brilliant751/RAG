package com.example.plugin.actions;

import com.example.plugin.service.CodeAnalysisService;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * 优化建议 Action
 */
public class OptimizeCodeAction extends AnAction {

    private final CodeAnalysisService codeAnalysisService = new CodeAnalysisService();

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) {
            return;
        }

        Editor editor = e.getData(CommonDataKeys.EDITOR);
        if (editor == null) {
            return;
        }

        String selectedText = editor.getSelectionModel().getSelectedText();
        if (selectedText == null || selectedText.trim().isEmpty()) {
            Messages.showWarningDialog(
                project,
                "Please select some code first.",
                "No Code Selected"
            );
            return;
        }

        ProgressManager.getInstance().run(new Task.Backgroundable(project, "Analyzing Code...", false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                try {
                    String suggestions = codeAnalysisService.suggestOptimizations(selectedText);

                    ApplicationManager.getApplication().invokeLater(() -> {
                        Messages.showMessageDialog(
                            project,
                            suggestions,
                            "Optimization Suggestions",
                            Messages.getInformationIcon()
                        );
                    });
                } catch (Exception ex) {
                    ApplicationManager.getApplication().invokeLater(() -> {
                        Messages.showErrorDialog(
                            project,
                            "Error: " + ex.getMessage(),
                            "Analysis Failed"
                        );
                    });
                }
            }
        });
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Editor editor = e.getData(CommonDataKeys.EDITOR);
        Project project = e.getProject();

        boolean hasSelection = editor != null &&
                              editor.getSelectionModel().hasSelection() &&
                              project != null;

        e.getPresentation().setEnabledAndVisible(hasSelection);
    }
}
