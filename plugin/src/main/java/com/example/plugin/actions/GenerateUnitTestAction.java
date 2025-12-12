package com.example.plugin.actions;

import com.example.plugin.service.TestGenerationService;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.*;
import com.intellij.openapi.command.WriteCommandAction;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

/**
 * 生成单元测试的 Action
 * 支持根据用户描述的测试场景生成 JUnit 测试
 */
public class GenerateUnitTestAction extends AnAction {

    private final TestGenerationService testGenerationService = new TestGenerationService();

    @Override
    public @NotNull com.intellij.openapi.actionSystem.ActionUpdateThread getActionUpdateThread() {
        return com.intellij.openapi.actionSystem.ActionUpdateThread.BGT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) {
            return;
        }

        Editor editor = e.getData(CommonDataKeys.EDITOR);
        PsiFile psiFile = e.getData(CommonDataKeys.PSI_FILE);
        if (editor == null) {
            return;
        }

        String selectedText = editor.getSelectionModel().getSelectedText();
        if (selectedText == null || selectedText.trim().isEmpty()) {
            Messages.showWarningDialog(
                    project,
                    "Please select the code (class or method) you want to generate tests for.",
                    "No Code Selected"
            );
            return;
        }

        // 显示增强的测试场景输入对话框
        TestScenarioDialog dialog = new TestScenarioDialog(project);
        if (!dialog.showAndGet()) {
            return;
        }

        String scenario = dialog.getScenario();

        ProgressManager.getInstance().run(new Task.Backgroundable(project, "Generating Unit Tests", false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                indicator.setIndeterminate(true);
                indicator.setText("Analyzing code and generating tests...");

                try {
                    String testCode;
                    if (scenario.trim().isEmpty()) {
                        testCode = testGenerationService.generateBasicTests(selectedText, "JUnit 5");
                    } else {
                        testCode = testGenerationService.generateUnitTest(selectedText, scenario, "JUnit 5");
                    }

                    // Clean up the code (remove markdown code blocks if present)
                    final String cleanedTestCode = cleanGeneratedCode(testCode);

                    ApplicationManager.getApplication().invokeLater(() ->
                        createTestFile(project, psiFile, cleanedTestCode)
                    );
                } catch (Exception ex) {
                    ApplicationManager.getApplication().invokeLater(() ->
                        Messages.showErrorDialog(
                                project,
                                "Error generating tests: " + ex.getMessage(),
                                "Generation Failed"
                        )
                    );
                }
            }
        });
    }

    private String cleanGeneratedCode(String code) {
        // Remove markdown code blocks
        code = code.replaceAll("```java\\n", "");
        code = code.replaceAll("```\\n", "");
        code = code.replaceAll("```", "");
        return code.trim();
    }

    private void createTestFile(Project project, PsiFile originalFile, String testCode) {
        // Extract the test class name from generated code
        String className = extractClassName(testCode);
        if (className == null) {
            className = "GeneratedTest";
        }

        String fileName = className + ".java";

        // Try to find the test directory
        VirtualFile testDir = findOrCreateTestDirectory(project, originalFile);

        if (testDir != null) {
            // Create file in test directory
            WriteCommandAction.runWriteCommandAction(project, () -> {
                try {
                    VirtualFile testFile = testDir.findChild(fileName);
                    if (testFile != null) {
                        // Ask user if they want to overwrite
                        int result = Messages.showYesNoDialog(
                                project,
                                "Test file '" + fileName + "' already exists. Overwrite?",
                                "File Exists",
                                Messages.getQuestionIcon()
                        );
                        if (result != Messages.YES) {
                            return;
                        }
                    } else {
                        testFile = testDir.createChildData(this, fileName);
                    }

                    testFile.setBinaryContent(testCode.getBytes());
                    FileEditorManager.getInstance(project).openFile(testFile, true);

                } catch (IOException e) {
                    Messages.showErrorDialog(
                            project,
                            "Failed to create test file: " + e.getMessage(),
                            "File Creation Failed"
                    );
                }
            });
        } else {
            // Fallback: show in a new editor tab using PsiFileFactory
            PsiFileFactory fileFactory = PsiFileFactory.getInstance(project);
            PsiFile psiFile = fileFactory.createFileFromText(
                    fileName,
                    com.intellij.openapi.fileTypes.FileTypeManager.getInstance()
                            .getFileTypeByExtension("java"),
                    testCode
            );

            // Show the file (it will be a scratch file)
            VirtualFile virtualFile = psiFile.getVirtualFile();
            if (virtualFile != null) {
                FileEditorManager.getInstance(project).openFile(virtualFile, true);
            } else {
                // Last resort: show in dialog
                Messages.showMessageDialog(
                        project,
                        testCode,
                        "Generated Unit Test - " + fileName,
                        Messages.getInformationIcon()
                );
            }
        }
    }

    private String extractClassName(String code) {
        // Extract class name from "public class ClassName" or "class ClassName"
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "(?:public\\s+)?class\\s+(\\w+)");
        java.util.regex.Matcher matcher = pattern.matcher(code);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private VirtualFile findOrCreateTestDirectory(Project project, PsiFile originalFile) {
        if (originalFile == null) {
            return null;
        }

        VirtualFile sourceFile = originalFile.getVirtualFile();
        if (sourceFile == null) {
            return null;
        }

        // Try to find the test directory
        // Common patterns: src/test/java, test, tests
        VirtualFile projectDir = project.getBaseDir();
        if (projectDir == null) {
            return null;
        }

        // Try common test directory patterns
        String[] testPaths = {
                "src/test/java",
                "src/test",
                "test/java",
                "test",
                "tests"
        };

        for (String testPath : testPaths) {
            VirtualFile testDir = projectDir.findFileByRelativePath(testPath);
            if (testDir != null && testDir.isDirectory()) {
                // Try to match the package structure
                return findOrCreatePackageDirectory(testDir, originalFile);
            }
        }

        // If no test directory found, try to create one
        try {
            VirtualFile srcDir = projectDir.findChild("src");
            if (srcDir != null && srcDir.isDirectory()) {
                VirtualFile testDir = srcDir.findChild("test");
                if (testDir == null) {
                    testDir = srcDir.createChildDirectory(this, "test");
                }
                VirtualFile javaDir = testDir.findChild("java");
                if (javaDir == null) {
                    javaDir = testDir.createChildDirectory(this, "java");
                }
                return findOrCreatePackageDirectory(javaDir, originalFile);
            }
        } catch (IOException e) {
            // Ignore and return null
        }

        return null;
    }

    private VirtualFile findOrCreatePackageDirectory(VirtualFile testRoot, PsiFile originalFile) {
        if (!(originalFile instanceof PsiJavaFile)) {
            return testRoot;
        }

        PsiJavaFile javaFile = (PsiJavaFile) originalFile;
        String packageName = javaFile.getPackageName();

        if (packageName.isEmpty()) {
            return testRoot;
        }

        // Create package directory structure
        String[] packageParts = packageName.split("\\.");
        VirtualFile currentDir = testRoot;

        try {
            for (String part : packageParts) {
                VirtualFile childDir = currentDir.findChild(part);
                if (childDir == null) {
                    childDir = currentDir.createChildDirectory(this, part);
                }
                currentDir = childDir;
            }
        } catch (IOException e) {
            return testRoot;
        }

        return currentDir;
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

    /**
     * Enhanced dialog for test scenario input
     */
    private static class TestScenarioDialog extends com.intellij.openapi.ui.DialogWrapper {
        private JTextArea scenarioTextArea;
        private JComboBox<String> exampleComboBox;

        protected TestScenarioDialog(Project project) {
            super(project);
            setTitle("Generate Unit Tests - Describe Test Scenarios");
            init();
        }

        @Override
        protected JComponent createCenterPanel() {
            JPanel panel = new JPanel(new BorderLayout(10, 10));
            panel.setPreferredSize(new Dimension(600, 400));

            // Instructions
            JLabel instructionsLabel = new JLabel(
                    "<html><body style='width: 550px'>" +
                    "<b>Describe the test scenarios you want to generate:</b><br><br>" +
                    "Please describe in natural language what specific scenarios, edge cases, or conditions " +
                    "you want to test. The more specific you are, the better the generated tests will be." +
                    "</body></html>"
            );
            panel.add(instructionsLabel, BorderLayout.NORTH);

            // Text area for scenario input
            scenarioTextArea = new JTextArea(10, 50);
            scenarioTextArea.setLineWrap(true);
            scenarioTextArea.setWrapStyleWord(true);
            scenarioTextArea.setText("Test all public methods with:\n" +
                    "- Normal/valid input cases\n" +
                    "- Edge cases (null, empty, boundary values)\n" +
                    "- Error handling scenarios");
            JScrollPane scrollPane = new JScrollPane(scenarioTextArea);
            panel.add(scrollPane, BorderLayout.CENTER);

            // Example scenarios dropdown
            JPanel examplePanel = new JPanel(new BorderLayout(5, 5));
            examplePanel.add(new JLabel("Quick Examples:"), BorderLayout.WEST);

            String[] examples = {
                    "Custom scenario...",
                    "Test all public methods with normal and edge cases",
                    "Test when user ID doesn't exist",
                    "Test empty string input validation",
                    "Test null pointer handling",
                    "Test boundary conditions (min/max values)",
                    "Test concurrent access scenarios",
                    "Test exception throwing for invalid inputs",
                    "Test database connection failures",
                    "Test authentication/authorization failures"
            };

            exampleComboBox = new JComboBox<>(examples);
            exampleComboBox.addActionListener(e -> {
                int selectedIndex = exampleComboBox.getSelectedIndex();
                if (selectedIndex > 0) {
                    scenarioTextArea.setText(examples[selectedIndex]);
                }
            });
            examplePanel.add(exampleComboBox, BorderLayout.CENTER);

            JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
            bottomPanel.add(examplePanel, BorderLayout.NORTH);

            JLabel tipLabel = new JLabel(
                    "<html><body style='width: 550px'>" +
                    "<i>💡 Tip: You can describe multiple scenarios, one per line or paragraph.</i>" +
                    "</body></html>"
            );
            bottomPanel.add(tipLabel, BorderLayout.SOUTH);

            panel.add(bottomPanel, BorderLayout.SOUTH);

            return panel;
        }

        public String getScenario() {
            return scenarioTextArea.getText().trim();
        }
    }
}
