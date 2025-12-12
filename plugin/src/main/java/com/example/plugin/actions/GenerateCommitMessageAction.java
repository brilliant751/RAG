package com.example.plugin.actions;

import com.example.plugin.service.GitCommitMessageService;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vcs.changes.ChangeListManager;
import com.intellij.openapi.vcs.changes.LocalChangeList;
import git4idea.repo.GitRepository;
import git4idea.repo.GitRepositoryManager;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;

/**
 * 生成 Git 提交信息的 Action
 */
public class GenerateCommitMessageAction extends AnAction {

    private final GitCommitMessageService commitMessageService = new GitCommitMessageService();

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) {
            return;
        }

        // Check if this is a Git repository
        GitRepositoryManager repositoryManager = GitRepositoryManager.getInstance(project);
        List<GitRepository> repositories = repositoryManager.getRepositories();

        if (repositories.isEmpty()) {
            Messages.showWarningDialog(
                project,
                "This project is not a Git repository.",
                "Not a Git Repository"
            );
            return;
        }

        ProgressManager.getInstance().run(new Task.Backgroundable(project, "Generating Commit Message...", false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                try {
                    // Get git diff
                    String gitDiff = getGitDiff(project);

                    if (gitDiff == null || gitDiff.trim().isEmpty()) {
                        ApplicationManager.getApplication().invokeLater(() -> {
                            Messages.showWarningDialog(
                                project,
                                "No staged changes found. Please stage your changes first.",
                                "No Changes"
                            );
                        });
                        return;
                    }

                    // Generate commit message
                    String commitMessage = commitMessageService.generateCommitMessage(gitDiff);

                    ApplicationManager.getApplication().invokeLater(() -> {
                        // Show the generated message and allow editing
                        String finalMessage = Messages.showMultilineInputDialog(
                            project,
                            "Review and edit the generated commit message:",
                            "Commit Message",
                            commitMessage,
                            Messages.getQuestionIcon(),
                            null
                        );

                        if (finalMessage != null && !finalMessage.trim().isEmpty()) {
                            // Copy to clipboard or set as commit message
                            Messages.showInfoMessage(
                                project,
                                "Commit message has been generated. You can now use it in your Git commit.",
                                "Success"
                            );
                        }
                    });
                } catch (Exception ex) {
                    ApplicationManager.getApplication().invokeLater(() -> {
                        Messages.showErrorDialog(
                            project,
                            "Error generating commit message: " + ex.getMessage(),
                            "Generation Failed"
                        );
                    });
                }
            }
        });
    }

    private String getGitDiff(Project project) {
        try {
            ProcessBuilder processBuilder = new ProcessBuilder(
                "git", "diff", "--cached"
            );
            processBuilder.directory(new java.io.File(project.getBasePath()));

            Process process = processBuilder.start();
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream())
            );

            StringBuilder diff = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                diff.append(line).append("\n");
            }

            process.waitFor();

            // If no staged changes, try unstaged changes
            if (diff.length() == 0) {
                processBuilder = new ProcessBuilder("git", "diff");
                processBuilder.directory(new java.io.File(project.getBasePath()));
                process = processBuilder.start();
                reader = new BufferedReader(new InputStreamReader(process.getInputStream()));

                while ((line = reader.readLine()) != null) {
                    diff.append(line).append("\n");
                }
                process.waitFor();
            }

            return diff.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();

        if (project == null) {
            e.getPresentation().setEnabledAndVisible(false);
            return;
        }

        GitRepositoryManager repositoryManager = GitRepositoryManager.getInstance(project);
        boolean isGitRepo = !repositoryManager.getRepositories().isEmpty();

        e.getPresentation().setEnabledAndVisible(isGitRepo);
    }
}

