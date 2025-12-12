package com.example.plugin;

import com.example.plugin.ui.ChatPanel;
import com.example.plugin.ui.CommitMessagePanel;
import com.example.plugin.ui.UnitTestGeneratorPanel;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import org.jetbrains.annotations.NotNull;

/**
 * RAG Assistant 工具窗口
 * Provides Chat, Unit Test Generation, and Commit Message Generation functionality
 */
public class AssistantToolWindow implements ToolWindowFactory {

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        ContentFactory contentFactory = ContentFactory.getInstance();

        // Chat Panel Tab
        ChatPanel chatPanel = new ChatPanel(project);
        Content chatContent = contentFactory.createContent(chatPanel, "Chat", false);
        toolWindow.getContentManager().addContent(chatContent);

        // Unit Test Generator Panel Tab
        UnitTestGeneratorPanel testGeneratorPanel = new UnitTestGeneratorPanel(project);
        Content testGenContent = contentFactory.createContent(testGeneratorPanel, "Unit Test Generator", false);
        toolWindow.getContentManager().addContent(testGenContent);

        // Commit Message Generator Panel Tab
        CommitMessagePanel commitMessagePanel = new CommitMessagePanel(project);
        Content commitMsgContent = contentFactory.createContent(commitMessagePanel, "Commit Message", false);
        toolWindow.getContentManager().addContent(commitMsgContent);
    }
}
