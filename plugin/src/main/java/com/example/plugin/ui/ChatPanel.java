package com.example.plugin.ui;

import com.example.plugin.config.PluginSettings;
import com.example.plugin.model.ChatMessage;
import com.example.plugin.model.DocumentChunk;
import com.example.plugin.service.ImprovedDocumentParserService;
import com.example.plugin.service.RAGService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBScrollPane;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * RAG 聊天面板
 */
public class ChatPanel extends JPanel {

    private final Project project;
    private final RAGService ragService;
    private final ImprovedDocumentParserService documentParser;

    private JTextPane chatDisplay;
    private JTextField inputField;
    private JButton sendButton;
    private JButton clearButton;
    private JButton indexButton;
    private JLabel statusLabel;
    private StyledDocument chatDocument;

    public ChatPanel(Project project) {
        this.project = project;
        this.ragService = new RAGService();
        this.documentParser = new ImprovedDocumentParserService();

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        // Top toolbar
        JPanel toolbar = createToolbar();
        add(toolbar, BorderLayout.NORTH);

        // Chat display area
        chatDisplay = new JTextPane();
        chatDisplay.setEditable(false);
        chatDisplay.setContentType("text/html");
        chatDocument = chatDisplay.getStyledDocument();

        JBScrollPane scrollPane = new JBScrollPane(chatDisplay);
        scrollPane.setVerticalScrollBarPolicy(JBScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        add(scrollPane, BorderLayout.CENTER);

        // Bottom panel with input area and status bar
        JPanel bottomPanel = new JPanel(new BorderLayout());

        // Input area
        JPanel inputPanel = createInputPanel();
        bottomPanel.add(inputPanel, BorderLayout.CENTER);

        // Status bar
        statusLabel = new JLabel("Ready");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5));
        bottomPanel.add(statusLabel, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);

        // Welcome message
        appendSystemMessage("Welcome! Please configure your API key in Settings and index documents to start.");
    }

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));

        indexButton = new JButton("Index Documents");
        indexButton.setToolTipText("Index course materials for RAG");
        indexButton.addActionListener(e -> indexDocuments());
        toolbar.add(indexButton);

        clearButton = new JButton("Clear Chat");
        clearButton.addActionListener(e -> clearChat());
        toolbar.add(clearButton);

        JButton settingsButton = new JButton("Settings");
        settingsButton.addActionListener(e -> openSettings());
        toolbar.add(settingsButton);

        return toolbar;
    }

    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));

        inputField = new JTextField();
        inputField.addActionListener(e -> sendMessage());
        panel.add(inputField, BorderLayout.CENTER);

        sendButton = new JButton("Send");
        sendButton.addActionListener(e -> sendMessage());
        panel.add(sendButton, BorderLayout.EAST);

        return panel;
    }

    private void sendMessage() {
        String message = inputField.getText().trim();
        if (message.isEmpty()) {
            return;
        }

        inputField.setText("");
        appendUserMessage(message);

        setUIEnabled(false);
        statusLabel.setText("Thinking...");

        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                ChatMessage response = ragService.askQuestion(message);

                SwingUtilities.invokeLater(() -> {
                    appendAssistantMessage(response);
                    statusLabel.setText("Ready");
                    setUIEnabled(true);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    appendErrorMessage("Error: " + ex.getMessage());
                    statusLabel.setText("Error occurred");
                    setUIEnabled(true);
                });
            }
        });
    }

    public void askQuestionWithContext(String question, String codeContext) {
        inputField.setText(question);
        appendUserMessage(question);

        setUIEnabled(false);
        statusLabel.setText("Thinking...");

        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                ChatMessage response = ragService.askQuestion(question, codeContext);

                SwingUtilities.invokeLater(() -> {
                    appendAssistantMessage(response);
                    statusLabel.setText("Ready");
                    setUIEnabled(true);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    appendErrorMessage("Error: " + ex.getMessage());
                    statusLabel.setText("Error occurred");
                    setUIEnabled(true);
                });
            }
        });
    }

    private void indexDocuments() {
        PluginSettings.State settings = PluginSettings.getInstance().getState();
        String path = settings.documentIndexPath;

        if (path == null || path.isEmpty()) {
            Messages.showWarningDialog(
                project,
                "Please set the documents path in settings first.",
                "No Documents Path"
            );
            return;
        }

        File directory = new File(path);
        if (!directory.exists() || !directory.isDirectory()) {
            Messages.showErrorDialog(
                project,
                "The specified path does not exist or is not a directory.",
                "Invalid Path"
            );
            return;
        }

        setUIEnabled(false);
        statusLabel.setText("Indexing documents...");

        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                ragService.clearIndex();
                List<DocumentChunk> chunks = documentParser.parseDirectory(directory);
                ragService.indexDocuments(chunks);

                SwingUtilities.invokeLater(() -> {
                    appendSystemMessage(String.format(
                        "Successfully indexed %d document chunks from %s",
                        chunks.size(),
                        path
                    ));
                    statusLabel.setText(String.format("Indexed %d chunks", chunks.size()));
                    setUIEnabled(true);
                });
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> {
                    appendErrorMessage("Error indexing documents: " + ex.getMessage());
                    statusLabel.setText("Indexing failed");
                    setUIEnabled(true);
                });
            }
        });
    }

    private void clearChat() {
        chatDisplay.setText("");
        ragService.clearHistory();
        appendSystemMessage("Chat cleared. Conversation history has been reset.");
    }

    private void openSettings() {
        Messages.showMessageDialog(
            project,
            "Please go to Settings > Tools > RAG Assistant Plugin to configure the plugin.",
            "Settings",
            Messages.getInformationIcon()
        );
    }

    private void appendUserMessage(String message) {
        appendMessage("You", message, new Color(59, 130, 246));
    }

    private void appendAssistantMessage(ChatMessage message) {
        StringBuilder content = new StringBuilder(message.getContent());

        if (message.hasSources()) {
            content.append("\n\n📚 Sources:\n");
            for (DocumentChunk chunk : message.getSources()) {
                content.append(String.format("  • %s (Relevance: %.2f)\n",
                    chunk.getCitation(),
                    chunk.getRelevanceScore()));
            }
        }

        appendMessage("Assistant", content.toString(), new Color(34, 197, 94));
    }

    private void appendSystemMessage(String message) {
        appendMessage("System", message, new Color(156, 163, 175));
    }

    private void appendErrorMessage(String message) {
        appendMessage("Error", message, new Color(239, 68, 68));
    }

    private void appendMessage(String sender, String message, Color color) {
        try {
            Style style = chatDisplay.addStyle("Style", null);
            StyleConstants.setForeground(style, color);
            StyleConstants.setBold(style, true);

            chatDocument.insertString(chatDocument.getLength(), sender + ": ", style);

            StyleConstants.setBold(style, false);
            StyleConstants.setForeground(style, JBColor.foreground());
            chatDocument.insertString(chatDocument.getLength(), message + "\n\n", style);

            // Auto-scroll to bottom
            chatDisplay.setCaretPosition(chatDocument.getLength());
        } catch (BadLocationException ex) {
            ex.printStackTrace();
        }
    }

    private void setUIEnabled(boolean enabled) {
        inputField.setEnabled(enabled);
        sendButton.setEnabled(enabled);
        indexButton.setEnabled(enabled);
        clearButton.setEnabled(enabled);
    }

    public RAGService getRagService() {
        return ragService;
    }
}

