package com.example.plugin.ui;

import com.example.plugin.service.TestGenerationService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.*;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBScrollPane;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Unit Test Generator Panel
 * Provides UI for generating unit tests with LLM assistance
 */
public class UnitTestGeneratorPanel extends JPanel {

    private final Project project;
    private final TestGenerationService testGenerationService;

    // UI Components
    private JComboBox<String> generationModeCombo;
    private JTextField sourceFileField;
    private JButton browseButton;
    private JTextArea scenarioTextArea;
    private JComboBox<String> quickExamplesCombo;
    private JComboBox<String> testFrameworkCombo;
    private JButton generateButton;
    private JButton clearButton;
    private JTextArea resultTextArea;
    private JLabel statusLabel;

    // Generation modes
    private static final String[] GENERATION_MODES = {
            "From Source File",
            "From Current Editor",
            "From Project Structure"
    };

    // Quick example scenarios
    private static final String[] QUICK_EXAMPLES = {
            "Custom scenario...",
            "Test all public methods with normal and edge cases",
            "Test with null/empty input validation",
            "Test boundary conditions (min/max values)",
            "Test exception handling for invalid inputs",
            "Test concurrent access scenarios",
            "Test database connection failures",
            "Test authentication/authorization scenarios"
    };

    // Test frameworks
    private static final String[] TEST_FRAMEWORKS = {
            "JUnit 5",
            "JUnit 4",
            "TestNG"
    };

    public UnitTestGeneratorPanel(Project project) {
        this.project = project;
        this.testGenerationService = new TestGenerationService();

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        // Main content panel
        JPanel mainPanel = new JPanel(new BorderLayout(5, 5));

        // Configuration panel (top)
        JPanel configPanel = createConfigurationPanel();
        mainPanel.add(configPanel, BorderLayout.NORTH);

        // Result panel (center)
        JPanel resultPanel = createResultPanel();
        mainPanel.add(resultPanel, BorderLayout.CENTER);

        add(mainPanel, BorderLayout.CENTER);

        // Status bar (bottom)
        statusLabel = new JLabel("Ready to generate unit tests");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5));
        add(statusLabel, BorderLayout.SOUTH);
    }

    private JPanel createConfigurationPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createTitledBorder("Test Generation Configuration"));
        // Set preferred size for the configuration panel
        panel.setPreferredSize(new Dimension(800, 450));
        panel.setMinimumSize(new Dimension(600, 400));

        // Generation mode
        JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        modePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        modePanel.add(new JLabel("Generation Mode:"));
        generationModeCombo = new JComboBox<>(GENERATION_MODES);
        generationModeCombo.addActionListener(e -> updateUIForMode());
        modePanel.add(generationModeCombo);
        panel.add(modePanel);

        panel.add(Box.createRigidArea(new Dimension(0, 5)));

        // Source file selection
        JPanel filePanel = new JPanel(new BorderLayout(3, 3));
        filePanel.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
        filePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        filePanel.add(new JLabel("Source File:"), BorderLayout.WEST);
        sourceFileField = new JTextField();
        sourceFileField.setToolTipText("Enter the path to the source file or click Browse");
        filePanel.add(sourceFileField, BorderLayout.CENTER);
        browseButton = new JButton("Browse...");
        browseButton.addActionListener(e -> browseSourceFile());
        filePanel.add(browseButton, BorderLayout.EAST);
        panel.add(filePanel);

        panel.add(Box.createRigidArea(new Dimension(0, 5)));


        // Test framework selection
        JPanel frameworkPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        frameworkPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        frameworkPanel.add(new JLabel("Test Framework:"));
        testFrameworkCombo = new JComboBox<>(TEST_FRAMEWORKS);
        frameworkPanel.add(testFrameworkCombo);
        panel.add(frameworkPanel);

        panel.add(Box.createRigidArea(new Dimension(0, 5)));

        // Scenario description
        JPanel scenarioPanel = new JPanel(new BorderLayout(2, 2));
        scenarioPanel.setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5));
        // Set size to ensure enough space for Quick Examples dropdown
        scenarioPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        scenarioPanel.setPreferredSize(new Dimension(600, 200));

        JLabel scenarioLabel = new JLabel("Test Scenario Description:");
        scenarioPanel.add(scenarioLabel, BorderLayout.NORTH);

        scenarioTextArea = new JTextArea(6, 40);
        scenarioTextArea.setLineWrap(true);
        scenarioTextArea.setWrapStyleWord(true);
        scenarioTextArea.setText("Test all public methods with:\n" +
                "- Normal/valid input cases\n" +
                "- Edge cases (null, empty, boundary values)\n" +
                "- Error handling scenarios");
        JBScrollPane scenarioScroll = new JBScrollPane(scenarioTextArea);
        scenarioScroll.setPreferredSize(new Dimension(580, 120));
        scenarioPanel.add(scenarioScroll, BorderLayout.CENTER);

        // Quick examples dropdown - ensure it has enough space
        JPanel examplePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        examplePanel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        examplePanel.add(new JLabel("Quick Examples:"));
        quickExamplesCombo = new JComboBox<>(QUICK_EXAMPLES);
        quickExamplesCombo.setPreferredSize(new Dimension(400, 50));
        quickExamplesCombo.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 0));
        quickExamplesCombo.addActionListener(e -> applyQuickExample());
        examplePanel.add(quickExamplesCombo);
        scenarioPanel.add(examplePanel, BorderLayout.SOUTH);

        panel.add(scenarioPanel);

        panel.add(Box.createRigidArea(new Dimension(0, 10)));

        // Action buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttonPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        generateButton = new JButton("Generate Unit Tests");
        generateButton.addActionListener(e -> generateUnitTests());
        buttonPanel.add(generateButton);

        clearButton = new JButton("Clear");
        clearButton.addActionListener(e -> clearResults());
        buttonPanel.add(clearButton);

        panel.add(buttonPanel);

        return panel;
    }

    private JPanel createResultPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Generated Test Code"));

        resultTextArea = new JTextArea(15, 40);
        resultTextArea.setEditable(false);
        resultTextArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JBScrollPane scrollPane = new JBScrollPane(resultTextArea);

        panel.add(scrollPane, BorderLayout.CENTER);

        // Action buttons for result
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton saveButton = new JButton("Save to Test File");
        saveButton.addActionListener(e -> saveGeneratedTest());
        actionPanel.add(saveButton);

        JButton copyButton = new JButton("Copy to Clipboard");
        copyButton.addActionListener(e -> copyToClipboard());
        actionPanel.add(copyButton);

        panel.add(actionPanel, BorderLayout.SOUTH);

        return panel;
    }

    private void updateUIForMode() {
        String mode = (String) generationModeCombo.getSelectedItem();
        boolean needsFile = "From Source File".equals(mode);
        sourceFileField.setEnabled(needsFile);
        browseButton.setEnabled(needsFile);
    }

    private void browseSourceFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Source File");
        fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);

        // Set current project directory as starting location
        VirtualFile baseDir = project.getBaseDir();
        if (baseDir != null) {
            fileChooser.setCurrentDirectory(new java.io.File(baseDir.getPath()));
        }

        // Filter for Java files
        fileChooser.setFileFilter(new javax.swing.filechooser.FileFilter() {
            @Override
            public boolean accept(java.io.File f) {
                return f.isDirectory() || f.getName().endsWith(".java");
            }

            @Override
            public String getDescription() {
                return "Java Source Files (*.java)";
            }
        });

        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            java.io.File selectedFile = fileChooser.getSelectedFile();
            sourceFileField.setText(selectedFile.getAbsolutePath());
        }
    }

    private void applyQuickExample() {
        int selectedIndex = quickExamplesCombo.getSelectedIndex();
        if (selectedIndex > 0) {
            scenarioTextArea.setText(QUICK_EXAMPLES[selectedIndex]);
        }
    }

    private void generateUnitTests() {
        String mode = (String) generationModeCombo.getSelectedItem();
        String scenario = scenarioTextArea.getText().trim();
        String framework = (String) testFrameworkCombo.getSelectedItem();

        // Validate input
        if (scenario.isEmpty()) {
            Messages.showWarningDialog(
                    project,
                    "Please describe the test scenarios you want to generate.",
                    "No Scenario Provided"
            );
            return;
        }

        // Get source code based on mode
        String sourceCode = null;
        PsiFile psiFile = null;

        try {
            if ("From Source File".equals(mode)) {
                String filePath = sourceFileField.getText().trim();
                if (filePath.isEmpty()) {
                    Messages.showWarningDialog(
                            project,
                            "Please select a source file.",
                            "No Source File"
                    );
                    return;
                }
                sourceCode = readSourceFile(filePath);
                VirtualFile vFile = project.getBaseDir().getFileSystem().findFileByPath(filePath);
                if (vFile != null) {
                    psiFile = PsiManager.getInstance(project).findFile(vFile);
                }
            } else if ("From Current Editor".equals(mode)) {
                FileEditorManager editorManager = FileEditorManager.getInstance(project);
                VirtualFile[] selectedFiles = editorManager.getSelectedFiles();
                if (selectedFiles.length == 0) {
                    Messages.showWarningDialog(
                            project,
                            "No file is currently open in the editor.",
                            "No File Open"
                    );
                    return;
                }
                psiFile = PsiManager.getInstance(project).findFile(selectedFiles[0]);
                if (psiFile != null) {
                    sourceCode = psiFile.getText();
                    sourceFileField.setText(selectedFiles[0].getPath());
                }
            } else {
                Messages.showInfoMessage(
                        project,
                        "Project structure mode is not yet implemented. Please use 'From Source File' or 'From Current Editor'.",
                        "Feature Not Available"
                );
                return;
            }

            if (sourceCode == null || sourceCode.trim().isEmpty()) {
                Messages.showWarningDialog(
                        project,
                        "Could not read source code from the selected file.",
                        "No Source Code"
                );
                return;
            }

            // Generate tests in background
            final String finalSourceCode = sourceCode;

            setUIEnabled(false);
            statusLabel.setText("Generating unit tests...");
            resultTextArea.setText("Please wait, generating tests...");

            ProgressManager.getInstance().run(new Task.Backgroundable(project, "Generating Unit Tests", false) {
                @Override
                public void run(@NotNull ProgressIndicator indicator) {
                    indicator.setIndeterminate(true);
                    indicator.setText("Analyzing code and generating tests...");

                    try {
                        String testCode = testGenerationService.generateUnitTest(finalSourceCode, scenario, framework);
                        String cleanedTestCode = cleanGeneratedCode(testCode);

                        ApplicationManager.getApplication().invokeLater(() -> {
                            resultTextArea.setText(cleanedTestCode);
                            resultTextArea.setForeground(JBColor.foreground());
                            statusLabel.setText("Test generation completed successfully");
                            setUIEnabled(true);
                        });
                    } catch (Exception ex) {
                        ApplicationManager.getApplication().invokeLater(() -> {
                            resultTextArea.setText("Error: " + ex.getMessage());
                            resultTextArea.setForeground(JBColor.RED);
                            statusLabel.setText("Test generation failed");
                            setUIEnabled(true);
                            Messages.showErrorDialog(
                                    project,
                                    "Error generating tests: " + ex.getMessage(),
                                    "Generation Failed"
                            );
                        });
                    }
                }
            });

        } catch (Exception ex) {
            Messages.showErrorDialog(
                    project,
                    "Error: " + ex.getMessage(),
                    "Error"
            );
        }
    }

    private String readSourceFile(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        return Files.readString(path);
    }

    private String cleanGeneratedCode(String code) {
        // Remove markdown code blocks
        code = code.replaceAll("```java\\n", "");
        code = code.replaceAll("```\\n", "");
        code = code.replaceAll("```", "");
        return code.trim();
    }

    private void saveGeneratedTest() {
        String testCode = resultTextArea.getText().trim();
        if (testCode.isEmpty() || testCode.startsWith("Error:")) {
            Messages.showWarningDialog(
                    project,
                    "No valid test code to save.",
                    "Nothing to Save"
            );
            return;
        }

        // Get source file from field
        String sourceFilePath = sourceFileField.getText().trim();
        if (sourceFilePath.isEmpty()) {
            Messages.showWarningDialog(
                    project,
                    "No source file specified.",
                    "No Source File"
            );
            return;
        }

        VirtualFile sourceVFile = project.getBaseDir().getFileSystem().findFileByPath(sourceFilePath);
        PsiFile sourcePsiFile = sourceVFile != null ? PsiManager.getInstance(project).findFile(sourceVFile) : null;

        createTestFile(project, sourcePsiFile, testCode);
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

                    // Open the file in editor
                    final VirtualFile finalTestFile = testFile;
                    ApplicationManager.getApplication().invokeLater(() -> {
                        FileEditorManager.getInstance(project).openFile(finalTestFile, true);
                        statusLabel.setText("Test file created: " + finalTestFile.getPath());
                        Messages.showInfoMessage(
                                project,
                                "Test file created successfully at:\n" + finalTestFile.getPath(),
                                "Success"
                        );
                    });

                } catch (IOException e) {
                    ApplicationManager.getApplication().invokeLater(() ->
                        Messages.showErrorDialog(
                                project,
                                "Failed to create test file: " + e.getMessage(),
                                "File Creation Failed"
                        )
                    );
                }
            });
        } else {
            Messages.showErrorDialog(
                    project,
                    "Could not find or create test directory. Please create 'src/test/java' manually.",
                    "Test Directory Not Found"
            );
        }
    }

    private String extractClassName(String code) {
        // Extract class name from "public class ClassName" or "class ClassName"
        // Try multiple patterns in order of specificity

        // Pattern 1: Standard test class declaration (most common)
        java.util.regex.Pattern pattern1 = java.util.regex.Pattern.compile(
                "^\\s*(?:public\\s+)?(?:abstract\\s+)?(?:final\\s+)?class\\s+(\\w+Test)\\s*(?:\\{|extends|implements)",
                java.util.regex.Pattern.MULTILINE);
        java.util.regex.Matcher matcher1 = pattern1.matcher(code);
        if (matcher1.find()) {
            return matcher1.group(1);
        }

        // Pattern 2: Any class declaration at line start
        java.util.regex.Pattern pattern2 = java.util.regex.Pattern.compile(
                "^\\s*(?:public\\s+)?(?:abstract\\s+)?(?:final\\s+)?class\\s+(\\w+)\\s*(?:\\{|extends|implements)",
                java.util.regex.Pattern.MULTILINE);
        java.util.regex.Matcher matcher2 = pattern2.matcher(code);
        if (matcher2.find()) {
            return matcher2.group(1);
        }

        // Pattern 3: Fallback - look for class keyword with proper boundaries
        java.util.regex.Pattern pattern3 = java.util.regex.Pattern.compile(
                "\\bclass\\s+(\\w+)\\s*(?:\\{|extends|implements)",
                java.util.regex.Pattern.MULTILINE);
        java.util.regex.Matcher matcher3 = pattern3.matcher(code);
        if (matcher3.find()) {
            String className = matcher3.group(1);
            // Verify it's not a Java keyword
            if (!isJavaKeyword(className)) {
                return className;
            }
        }

        return null;
    }

    private boolean isJavaKeyword(String word) {
        // List of Java keywords that should not be class names
        String[] keywords = {
            "abstract", "assert", "boolean", "break", "byte", "case", "catch",
            "char", "class", "const", "continue", "default", "do", "double",
            "else", "enum", "extends", "final", "finally", "float", "for",
            "goto", "if", "implements", "import", "instanceof", "int",
            "interface", "long", "native", "new", "package", "private",
            "protected", "public", "return", "short", "static", "strictfp",
            "super", "switch", "synchronized", "this", "throw", "throws",
            "transient", "try", "void", "volatile", "while"
        };
        for (String keyword : keywords) {
            if (keyword.equals(word)) {
                return true;
            }
        }
        return false;
    }

    private VirtualFile findOrCreateTestDirectory(Project project, PsiFile originalFile) {
        if (originalFile == null) {
            return null;
        }

        VirtualFile sourceFile = originalFile.getVirtualFile();
        if (sourceFile == null) {
            return null;
        }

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

    private void copyToClipboard() {
        String testCode = resultTextArea.getText().trim();
        if (testCode.isEmpty() || testCode.startsWith("Error:")) {
            Messages.showWarningDialog(
                    project,
                    "No valid test code to copy.",
                    "Nothing to Copy"
            );
            return;
        }

        java.awt.datatransfer.StringSelection selection = new java.awt.datatransfer.StringSelection(testCode);
        java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);

        statusLabel.setText("Test code copied to clipboard");
        Messages.showInfoMessage(
                project,
                "Test code has been copied to clipboard.",
                "Copied"
        );
    }

    private void clearResults() {
        resultTextArea.setText("");
        scenarioTextArea.setText("Test all public methods with:\n" +
                "- Normal/valid input cases\n" +
                "- Edge cases (null, empty, boundary values)\n" +
                "- Error handling scenarios");
        quickExamplesCombo.setSelectedIndex(0);
        statusLabel.setText("Ready to generate unit tests");
    }

    private void setUIEnabled(boolean enabled) {
        generationModeCombo.setEnabled(enabled);
        sourceFileField.setEnabled(enabled);
        browseButton.setEnabled(enabled);
        scenarioTextArea.setEnabled(enabled);
        quickExamplesCombo.setEnabled(enabled);
        testFrameworkCombo.setEnabled(enabled);
        generateButton.setEnabled(enabled);
        clearButton.setEnabled(enabled);
    }
}

