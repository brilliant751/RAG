package com.example.plugin.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Git 提交信息生成服务
 */
public class GitCommitMessageService {

    private final UnifiedLLMService llmService;

    public GitCommitMessageService() {
        this.llmService = new UnifiedLLMService();
    }

    /**
     * 根据 git diff 生成提交信息
     * 分析所有已修改的文件，提取变更信息，并使用 LLM 生成规范的提交信息
     */
    public String generateCommitMessage(String gitDiff) throws IOException {
        // Analyze the diff to understand the changes
        DiffAnalysis analysis = analyzeDiff(gitDiff);

        List<UnifiedLLMService.Message> messages = new ArrayList<>();

        // 系统提示
        String systemPrompt = "You are an expert at writing Git commit messages. " +
                "Your task is to analyze code changes and generate clear, concise commit messages " +
                "following the Conventional Commits specification. " +
                "The format should be: <type>(<scope>): <description>\n\n" +
                "Types:\n" +
                "- feat: A new feature\n" +
                "- fix: A bug fix\n" +
                "- docs: Documentation changes\n" +
                "- style: Code style changes (formatting, missing semicolons, etc.)\n" +
                "- refactor: Code refactoring without changing functionality\n" +
                "- perf: Performance improvements\n" +
                "- test: Adding or updating tests\n" +
                "- chore: Maintenance tasks, dependency updates\n" +
                "- ci: CI/CD configuration changes\n" +
                "- build: Build system changes\n\n" +
                "Keep the subject line under 72 characters.\n" +
                "If changes are complex, add a body with more details.";
        messages.add(UnifiedLLMService.systemMessage(systemPrompt));

        // 用户提示
        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Analyze the following git diff and generate a commit message:\n\n");

        // Add analysis summary
        if (analysis.hasChanges()) {
            userPrompt.append("Summary of changes:\n");
            userPrompt.append("- Files modified: ").append(analysis.getModifiedFilesCount()).append("\n");
            userPrompt.append("- Lines added: ").append(analysis.getLinesAdded()).append("\n");
            userPrompt.append("- Lines deleted: ").append(analysis.getLinesDeleted()).append("\n");
            userPrompt.append("- Main files: ").append(String.join(", ", analysis.getMainFiles())).append("\n\n");
        }

        userPrompt.append("Git diff:\n");
        userPrompt.append("```diff\n");
        // Limit diff size to avoid token limits
        String limitedDiff = gitDiff.length() > 8000 ? gitDiff.substring(0, 8000) + "\n... (diff truncated)" : gitDiff;
        userPrompt.append(limitedDiff);
        userPrompt.append("\n```\n\n");
        userPrompt.append("Generate a commit message following these rules:\n");
        userPrompt.append("1. Use conventional commit format: <type>(<scope>): <description>\n");
        userPrompt.append("2. Choose the most appropriate type based on the changes\n");
        userPrompt.append("3. Keep subject line concise (under 72 chars)\n");
        userPrompt.append("4. Add body with bullet points if changes are complex\n");
        userPrompt.append("5. Focus on WHAT changed and WHY, not HOW\n");
        userPrompt.append("6. Be specific about the component or module affected\n\n");
        userPrompt.append("Provide only the commit message, no other text or explanations.");

        messages.add(UnifiedLLMService.userMessage(userPrompt.toString()));

        // 调用 LLM
        return llmService.chat(messages);
    }

    /**
     * 分析 git diff 内容，提取关键信息
     */
    private DiffAnalysis analyzeDiff(String gitDiff) {
        DiffAnalysis analysis = new DiffAnalysis();

        if (gitDiff == null || gitDiff.trim().isEmpty()) {
            return analysis;
        }

        String[] lines = gitDiff.split("\n");
        String currentFile = null;

        for (String line : lines) {
            if (line.startsWith("diff --git")) {
                // Extract filename
                String[] parts = line.split(" ");
                if (parts.length >= 4) {
                    currentFile = parts[3].substring(2); // Remove "b/" prefix
                    analysis.addFile(currentFile);
                }
            } else if (line.startsWith("+") && !line.startsWith("+++")) {
                analysis.incrementLinesAdded();
            } else if (line.startsWith("-") && !line.startsWith("---")) {
                analysis.incrementLinesDeleted();
            }
        }

        return analysis;
    }

    /**
     * Diff 分析结果
     */
    private static class DiffAnalysis {
        private final List<String> modifiedFiles = new ArrayList<>();
        private int linesAdded = 0;
        private int linesDeleted = 0;

        public void addFile(String file) {
            modifiedFiles.add(file);
        }

        public void incrementLinesAdded() {
            linesAdded++;
        }

        public void incrementLinesDeleted() {
            linesDeleted++;
        }

        public boolean hasChanges() {
            return !modifiedFiles.isEmpty();
        }

        public int getModifiedFilesCount() {
            return modifiedFiles.size();
        }

        public int getLinesAdded() {
            return linesAdded;
        }

        public int getLinesDeleted() {
            return linesDeleted;
        }

        public List<String> getMainFiles() {
            // Return first 3 files as main files
            return modifiedFiles.stream().limit(3).toList();
        }
    }

    /**
     * 生成带详细说明的提交信息
     */
    public CommitMessage generateDetailedCommitMessage(String gitDiff) throws IOException {
        String fullMessage = generateCommitMessage(gitDiff);
        return parseCommitMessage(fullMessage);
    }

    /**
     * 解析提交信息为结构化格式
     */
    private CommitMessage parseCommitMessage(String message) {
        String[] lines = message.split("\n", 2);
        String subject = lines[0].trim();
        String body = lines.length > 1 ? lines[1].trim() : "";

        return new CommitMessage(subject, body);
    }

    /**
     * 提交信息模型
     */
    public static class CommitMessage {
        private final String subject;
        private final String body;

        public CommitMessage(String subject, String body) {
            this.subject = subject;
            this.body = body;
        }

        public String getSubject() {
            return subject;
        }

        public String getBody() {
            return body;
        }

        public String getFullMessage() {
            if (body.isEmpty()) {
                return subject;
            }
            return subject + "\n\n" + body;
        }

        @Override
        public String toString() {
            return getFullMessage();
        }
    }
}

