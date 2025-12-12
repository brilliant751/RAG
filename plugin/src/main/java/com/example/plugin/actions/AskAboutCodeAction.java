package com.example.plugin.actions;

import com.example.plugin.ui.ChatPanel;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.ui.content.Content;
import org.jetbrains.annotations.NotNull;

/**
 * 询问选中代码的 Action
 */
public class AskAboutCodeAction extends AnAction {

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

        // 询问用户问题
        String question = Messages.showInputDialog(
                project,
                "What would you like to know about this code?",
                "Ask About Code",
                Messages.getQuestionIcon()
        );

        if (question == null || question.trim().isEmpty()) {
            return;
        }

        // 打开工具窗口并发送问题
        ToolWindow toolWindow = ToolWindowManager.getInstance(project)
                .getToolWindow("AssistantToolWindow");

        if (toolWindow != null) {
            toolWindow.show(() -> {
                Content content = toolWindow.getContentManager().getContent(0);
                if (content != null && content.getComponent() instanceof ChatPanel) {
                    ChatPanel chatPanel = (ChatPanel) content.getComponent();
                    chatPanel.askQuestionWithContext(question, selectedText);
                }
            });
        }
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

