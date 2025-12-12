package com.example.plugin.ui;

import com.example.plugin.service.GitCommitMessageService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBScrollPane;
import git4idea.repo.GitRepository;
import git4idea.repo.GitRepositoryManager;

import javax.swing.*;
import java.awt.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.List;

/**
 * Git Commit Message Generator Panel
 * Provides UI for generating commit messages using LLM
 */
public class CommitMessagePanel extends JPanel {

    private final Project project;
    private final GitCommitMessageService commitMessageService;

    // UI Components
    private JTextArea changedFilesArea;
    private JTextArea diffPreviewArea;
    private JTextArea generatedMessageArea;
    private JButton refreshButton;
    private JButton generateButton;
    private JButton copyButton;
    private JButton clearButton;
    private JLabel statusLabel;
    private JLabel repoStatusLabel;
    private JCheckBox includeStagedCheckBox;
    private JCheckBox includeUnstagedCheckBox;

    public CommitMessagePanel(Project project) {
        this.project = project;
        this.commitMessageService = new GitCommitMessageService();

        initUI();
        checkGitRepository();
    }

    private void initUI() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        // Main content panel
        JPanel mainPanel = new JPanel(new BorderLayout(5, 5));

        // Top panel - Repository status and controls
        JPanel topPanel = createTopPanel();
        mainPanel.add(topPanel, BorderLayout.NORTH);

        // Center panel - Split between changed files and diff preview
        JSplitPane centerSplitPane = createCenterPanel();
        mainPanel.add(centerSplitPane, BorderLayout.CENTER);

        // Bottom panel - Generated commit message
        JPanel bottomPanel = createBottomPanel();
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        add(mainPanel, BorderLayout.CENTER);

        // Status bar
        statusLabel = new JLabel("Ready");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5));
        add(statusLabel, BorderLayout.SOUTH);
    }

    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Git Repository Status"));
        panel.setPreferredSize(new Dimension(800, 200));
        panel.setMinimumSize(new Dimension(600, 180));

        // Repository status label
        repoStatusLabel = new JLabel("Checking repository...");
        repoStatusLabel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        panel.add(repoStatusLabel, BorderLayout.NORTH);

        // Control panel
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        // Checkboxes for what to include
        includeStagedCheckBox = new JCheckBox("Include Staged Changes", true);
        includeUnstagedCheckBox = new JCheckBox("Include Unstaged Changes", true);
        controlPanel.add(includeStagedCheckBox);
        controlPanel.add(includeUnstagedCheckBox);

        // Refresh button
        refreshButton = new JButton("Refresh");
        refreshButton.setToolTipText("Refresh changed files and diff preview");
        refreshButton.addActionListener(e -> refreshChanges());
        controlPanel.add(refreshButton);

        // Generate button
        generateButton = new JButton("Generate Commit Message");
        generateButton.setToolTipText("Generate commit message using AI");
        generateButton.addActionListener(e -> generateCommitMessage());
        controlPanel.add(generateButton);

        panel.add(controlPanel, BorderLayout.CENTER);

        return panel;
    }

    private JSplitPane createCenterPanel() {
        // Left panel - Changed files list
        JPanel changedFilesPanel = new JPanel(new BorderLayout(5, 5));
        changedFilesPanel.setBorder(BorderFactory.createTitledBorder("Changed Files"));

        changedFilesArea = new JTextArea(10, 30);
        changedFilesArea.setEditable(false);
        changedFilesArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JBScrollPane changedFilesScroll = new JBScrollPane(changedFilesArea);
        changedFilesPanel.add(changedFilesScroll, BorderLayout.CENTER);

        // Right panel - Diff preview
        JPanel diffPanel = new JPanel(new BorderLayout(5, 5));
        diffPanel.setBorder(BorderFactory.createTitledBorder("Diff Preview"));

        diffPreviewArea = new JTextArea(10, 40);
        diffPreviewArea.setEditable(false);
        diffPreviewArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        JBScrollPane diffScroll = new JBScrollPane(diffPreviewArea);
        diffPanel.add(diffScroll, BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, changedFilesPanel, diffPanel);
        splitPane.setDividerLocation(300);
        splitPane.setResizeWeight(0.3);

        return splitPane;
    }

    private JPanel createBottomPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Generated Commit Message"));
        panel.setPreferredSize(new Dimension(0, 200));

        generatedMessageArea = new JTextArea(6, 40);
        generatedMessageArea.setLineWrap(true);
        generatedMessageArea.setWrapStyleWord(true);
        generatedMessageArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JBScrollPane messageScroll = new JBScrollPane(generatedMessageArea);
        panel.add(messageScroll, BorderLayout.CENTER);

        // Action buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        copyButton = new JButton("Copy to Clipboard");
        copyButton.setEnabled(false);
        copyButton.addActionListener(e -> copyToClipboard());
        buttonPanel.add(copyButton);

        clearButton = new JButton("Clear");
        clearButton.addActionListener(e -> clearGeneratedMessage());
        buttonPanel.add(clearButton);

        panel.add(buttonPanel, BorderLayout.SOUTH);

        return panel;
    }

    private void checkGitRepository() {
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                String basePath = project.getBasePath();
                if (basePath == null) {
                    SwingUtilities.invokeLater(() -> {
                        repoStatusLabel.setText("⚠️  Cannot determine project path.");
                        repoStatusLabel.setForeground(JBColor.RED);
                        setButtonsEnabled(false);
                    });
                    return;
                }

                // First, check if .git directory exists in file system
                File gitDir = new File(basePath, ".git");
                boolean hasGitDir = gitDir.exists() && gitDir.isDirectory();

                // Also try IntelliJ's Git API
                GitRepositoryManager repositoryManager = GitRepositoryManager.getInstance(project);
                List<GitRepository> repositories = repositoryManager.getRepositories();

                SwingUtilities.invokeLater(() -> {
                    if (!hasGitDir && repositories.isEmpty()) {
                        repoStatusLabel.setText("⚠️  No Git repository found. Please create a Git repository first.");
                        repoStatusLabel.setForeground(JBColor.RED);
                        setButtonsEnabled(false);
                    } else {
                        // Get branch name
                        String currentBranch = "unknown";
                        if (!repositories.isEmpty()) {
                            GitRepository repo = repositories.get(0);
                            String branch = repo.getCurrentBranchName();
                            if (branch != null) {
                                currentBranch = branch;
                            }
                        } else {
                            // Try to get branch from git command
                            currentBranch = getCurrentBranchFromCommand();
                        }

                        repoStatusLabel.setText("✓ Git repository found. Current branch: " + currentBranch);
                        repoStatusLabel.setForeground(JBColor.GREEN);
                        setButtonsEnabled(true);

                        // Auto-refresh changes
                        refreshChanges();
                    }
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    repoStatusLabel.setText("⚠️  Error checking Git repository: " + e.getMessage());
                    repoStatusLabel.setForeground(JBColor.RED);
                    setButtonsEnabled(false);
                });
            }
        });
    }

    private String getCurrentBranchFromCommand() {
        try {
            String basePath = project.getBasePath();
            if (basePath == null) return "unknown";

            ProcessBuilder pb = new ProcessBuilder("git", "rev-parse", "--abbrev-ref", "HEAD");
            pb.directory(new File(basePath));
            Process process = pb.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String branch = reader.readLine();
            process.waitFor();

            return (branch != null && !branch.trim().isEmpty()) ? branch.trim() : "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }

    private void refreshChanges() {
        // Check repository first - check file system
        String basePath = project.getBasePath();
        if (basePath == null) {
            Messages.showWarningDialog(
                    project,
                    "Cannot determine project path.",
                    "Error"
            );
            return;
        }

        File gitDir = new File(basePath, ".git");
        if (!gitDir.exists() || !gitDir.isDirectory()) {
            Messages.showWarningDialog(
                    project,
                    "This project is not a Git repository. Please initialize Git first.\n" +
                    "Project path: " + basePath,
                    "No Git Repository"
            );
            return;
        }

        statusLabel.setText("Refreshing changes...");
        setButtonsEnabled(false);

        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                // Get changed files
                String changedFiles = getChangedFiles();

                // Get diff
                String diff = getGitDiff();

                // Get recent commit
                String recentCommit = getRecentCommit();

                SwingUtilities.invokeLater(() -> {
                    if (changedFiles.isEmpty() && diff.isEmpty()) {
                        changedFilesArea.setText("No changes detected.\n\n" +
                                "Make sure you have:\n" +
                                "- Modified some files\n" +
                                "- Staged changes (if 'Include Staged' is checked)\n" +
                                "- Unstaged changes (if 'Include Unstaged' is checked)");
                        diffPreviewArea.setText("No diff available.");
                    } else {
                        StringBuilder filesDisplay = new StringBuilder();
                        if (!recentCommit.isEmpty()) {
                            filesDisplay.append("Recent Commit:\n");
                            filesDisplay.append(recentCommit);
                            filesDisplay.append("\n\n");
                        }
                        filesDisplay.append("Changed Files:\n");
                        filesDisplay.append(changedFiles.isEmpty() ? "No files changed" : changedFiles);

                        changedFilesArea.setText(filesDisplay.toString());
                        diffPreviewArea.setText(diff.isEmpty() ? "No diff available" : diff);
                    }

                    statusLabel.setText("Ready");
                    setButtonsEnabled(true);
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Error: " + e.getMessage());
                    Messages.showErrorDialog(
                            project,
                            "Failed to refresh changes: " + e.getMessage(),
                            "Refresh Error"
                    );
                    setButtonsEnabled(true);
                });
            }
        });
    }

    private void generateCommitMessage() {
        String diff = diffPreviewArea.getText();

        if (diff == null || diff.trim().isEmpty() || diff.equals("No diff available")) {
            Messages.showWarningDialog(
                    project,
                    "No changes detected. Please make some changes and refresh.",
                    "No Changes"
            );
            return;
        }

        statusLabel.setText("Generating commit message...");
        setButtonsEnabled(false);
        generatedMessageArea.setText("Analyzing changes and generating message...");

        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                String commitMessage = commitMessageService.generateCommitMessage(diff);

                SwingUtilities.invokeLater(() -> {
                    generatedMessageArea.setText(commitMessage);
                    copyButton.setEnabled(true);
                    statusLabel.setText("Commit message generated successfully");
                    setButtonsEnabled(true);
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    generatedMessageArea.setText("Error: " + e.getMessage());
                    statusLabel.setText("Failed to generate commit message");
                    Messages.showErrorDialog(
                            project,
                            "Failed to generate commit message: " + e.getMessage(),
                            "Generation Error"
                    );
                    setButtonsEnabled(true);
                });
            }
        });
    }

    private String getChangedFiles() {
        try {
            String basePath = project.getBasePath();
            if (basePath == null) return "";

            ProcessBuilder pb = new ProcessBuilder("git", "status", "--short");
            pb.directory(new File(basePath));
            Process process = pb.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder result = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                result.append(line).append("\n");
            }
            process.waitFor();

            return result.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private String getGitDiff() {
        try {
            String basePath = project.getBasePath();
            if (basePath == null) return "";

            StringBuilder diff = new StringBuilder();

            // Get staged changes if checked
            if (includeStagedCheckBox.isSelected()) {
                ProcessBuilder pb = new ProcessBuilder("git", "diff", "--cached");
                pb.directory(new File(basePath));
                Process process = pb.start();

                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) {
                    diff.append(line).append("\n");
                }
                process.waitFor();
            }

            // Get unstaged changes if checked
            if (includeUnstagedCheckBox.isSelected()) {
                if (!diff.isEmpty()) {
                    diff.append("\n=== UNSTAGED CHANGES ===\n\n");
                }

                ProcessBuilder pb = new ProcessBuilder("git", "diff");
                pb.directory(new File(basePath));
                Process process = pb.start();

                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) {
                    diff.append(line).append("\n");
                }
                process.waitFor();
            }

            return diff.toString();
        } catch (Exception e) {
            return "Error getting diff: " + e.getMessage();
        }
    }

    private String getRecentCommit() {
        try {
            String basePath = project.getBasePath();
            if (basePath == null) return "";

            ProcessBuilder pb = new ProcessBuilder("git", "log", "-1", "--oneline");
            pb.directory(new File(basePath));
            Process process = pb.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder result = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                result.append(line).append("\n");
            }
            process.waitFor();

            return result.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private void copyToClipboard() {
        String message = generatedMessageArea.getText();
        if (message != null && !message.trim().isEmpty()) {
            java.awt.datatransfer.StringSelection selection =
                    new java.awt.datatransfer.StringSelection(message);
            java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);

            statusLabel.setText("Commit message copied to clipboard");
            Messages.showInfoMessage(
                    project,
                    "Commit message has been copied to clipboard. You can now paste it in your Git commit.",
                    "Copied"
            );
        }
    }

    private void clearGeneratedMessage() {
        generatedMessageArea.setText("");
        copyButton.setEnabled(false);
        statusLabel.setText("Ready");
    }

    private void setButtonsEnabled(boolean enabled) {
        refreshButton.setEnabled(enabled);
        generateButton.setEnabled(enabled);
        includeStagedCheckBox.setEnabled(enabled);
        includeUnstagedCheckBox.setEnabled(enabled);
    }
}

