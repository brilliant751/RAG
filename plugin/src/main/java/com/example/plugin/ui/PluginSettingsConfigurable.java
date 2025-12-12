package com.example.plugin.ui;

import com.example.plugin.config.PluginSettings;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.util.NlsContexts;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;

/**
 * 插件设置界面
 */
public class PluginSettingsConfigurable implements Configurable {

    private JPanel mainPanel;
    private JTextField apiKeyField;
    private JTextField apiBaseUrlField;
    private JTextField modelNameField;
    private JTextField documentPathField;
    private JSpinner maxResultsSpinner;
    private JSpinner thresholdSpinner;
    private JSpinner temperatureSpinner;
    private JSpinner maxTokensSpinner;
    private JComboBox<String> modelPresetCombo;
    private JComboBox<String> providerCombo;

    @Override
    public @NlsContexts.ConfigurableName String getDisplayName() {
        return "RAG Assistant Plugin";
    }

    @Nullable
    @Override
    public JComponent createComponent() {
        mainPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        // API Settings
        addSectionTitle(mainPanel, gbc, "LLM API Settings", 0);

        // Provider Selector
        gbc.gridy = 1;
        String[] providers = {"Zhipu AI (智谱)", "OpenAI Compatible", "Local Ollama"};
        providerCombo = new JComboBox<>(providers);
        addLabeledComponent(mainPanel, gbc, "LLM Provider:", providerCombo);

        // Model Preset Selector
        gbc.gridy = 2;
        String[] modelPresets = {
            "Custom",
            "GLM-4.5-Flash (推荐)",
            "GLM-4",
            "GLM-4-Flash",
            "GLM-3-Turbo",
            "OpenAI GPT-3.5",
            "OpenAI GPT-4",
            "Qwen-Turbo",
            "Qwen-Plus",
            "Qwen-Max",
            "Local Ollama"
        };
        modelPresetCombo = new JComboBox<>(modelPresets);
        modelPresetCombo.addActionListener(e -> applyModelPreset((String) modelPresetCombo.getSelectedItem()));
        addLabeledComponent(mainPanel, gbc, "Model Preset:", modelPresetCombo);

        gbc.gridy = 3;
        addLabeledField(mainPanel, gbc, "API Key:", apiKeyField = new JPasswordField(30));

        gbc.gridy = 4;
        apiBaseUrlField = new JTextField(30);
        JPanel urlPanel = new JPanel(new BorderLayout());
        urlPanel.add(apiBaseUrlField, BorderLayout.CENTER);
        JLabel urlHint = new JLabel("ℹ️");
        urlHint.setToolTipText("<html>OpenAI: https://api.openai.com/v1<br>" +
                               "ChatGLM: https://open.bigmodel.cn/api/paas/v4<br>" +
                               "Qwen: https://dashscope.aliyuncs.com/compatible-mode/v1<br>" +
                               "Ollama: http://localhost:11434/v1</html>");
        urlPanel.add(urlHint, BorderLayout.EAST);
        addLabeledComponent(mainPanel, gbc, "API Base URL:", urlPanel);

        gbc.gridy = 5;
        modelNameField = new JTextField(30);
        JPanel modelPanel = new JPanel(new BorderLayout());
        modelPanel.add(modelNameField, BorderLayout.CENTER);
        JLabel modelHint = new JLabel("ℹ️");
        modelHint.setToolTipText("<html>Zhipu: glm-4.5-flash, glm-4, glm-4-flash, glm-3-turbo<br>" +
                                 "OpenAI: gpt-3.5-turbo, gpt-4<br>" +
                                 "Qwen: qwen-turbo, qwen-plus, qwen-max<br>" +
                                 "Ollama: qwen:7b, llama2:7b, etc.</html>");
        modelPanel.add(modelHint, BorderLayout.EAST);
        addLabeledComponent(mainPanel, gbc, "Model Name:", modelPanel);

        // Document Settings
        addSectionTitle(mainPanel, gbc, "Document Settings", 6);

        gbc.gridy = 7;
        JPanel pathPanel = new JPanel(new BorderLayout());
        documentPathField = new JTextField(25);
        JButton browseButton = new JButton("Browse...");
        browseButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(mainPanel) == JFileChooser.APPROVE_OPTION) {
                documentPathField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        pathPanel.add(documentPathField, BorderLayout.CENTER);
        pathPanel.add(browseButton, BorderLayout.EAST);
        addLabeledComponent(mainPanel, gbc, "Documents Path:", pathPanel);

        // RAG Settings
        addSectionTitle(mainPanel, gbc, "RAG Settings", 8);

        gbc.gridy = 9;
        maxResultsSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 10, 1));
        addLabeledComponent(mainPanel, gbc, "Max Retrieval Results:", maxResultsSpinner);

        gbc.gridy = 10;
        thresholdSpinner = new JSpinner(new SpinnerNumberModel(0.5, 0.0, 1.0, 0.1));
        addLabeledComponent(mainPanel, gbc, "Relevance Threshold:", thresholdSpinner);

        // Model Parameters
        addSectionTitle(mainPanel, gbc, "Model Parameters", 11);

        gbc.gridy = 12;
        temperatureSpinner = new JSpinner(new SpinnerNumberModel(0.7, 0.0, 2.0, 0.1));
        addLabeledComponent(mainPanel, gbc, "Temperature:", temperatureSpinner);

        gbc.gridy = 13;
        maxTokensSpinner = new JSpinner(new SpinnerNumberModel(1000, 100, 4000, 100));
        addLabeledComponent(mainPanel, gbc, "Max Tokens:", maxTokensSpinner);

        // Fill remaining space
        gbc.gridy = 14;
        gbc.weighty = 1.0;
        mainPanel.add(new JPanel(), gbc);

        reset();
        return mainPanel;
    }

    private void addSectionTitle(JPanel panel, GridBagConstraints gbc, String title, int row) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        JLabel label = new JLabel(title);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        panel.add(label, gbc);
        gbc.gridwidth = 1;
    }

    private void addLabeledField(JPanel panel, GridBagConstraints gbc, String label, JTextField field) {
        addLabeledComponent(panel, gbc, label, field);
    }

    private void addLabeledComponent(JPanel panel, GridBagConstraints gbc, String label, JComponent component) {
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(component, gbc);
    }

    @Override
    public boolean isModified() {
        PluginSettings.State settings = PluginSettings.getInstance().getState();
        String provider = getProviderFromCombo((String) providerCombo.getSelectedItem());
        return !provider.equals(settings.llmProvider) ||
               !apiKeyField.getText().equals(settings.apiKey) ||
               !apiBaseUrlField.getText().equals(settings.apiBaseUrl) ||
               !modelNameField.getText().equals(settings.modelName) ||
               !documentPathField.getText().equals(settings.documentIndexPath) ||
               (int)maxResultsSpinner.getValue() != settings.maxRetrievalResults ||
               (double)thresholdSpinner.getValue() != settings.relevanceThreshold ||
               (double)temperatureSpinner.getValue() != settings.temperature ||
               (int)maxTokensSpinner.getValue() != settings.maxTokens;
    }

    @Override
    public void apply() {
        PluginSettings.State settings = PluginSettings.getInstance().getState();
        settings.llmProvider = getProviderFromCombo((String) providerCombo.getSelectedItem());
        settings.apiKey = apiKeyField.getText();
        settings.apiBaseUrl = apiBaseUrlField.getText();
        settings.modelName = modelNameField.getText();
        settings.documentIndexPath = documentPathField.getText();
        settings.maxRetrievalResults = (int) maxResultsSpinner.getValue();
        settings.relevanceThreshold = (double) thresholdSpinner.getValue();
        settings.temperature = (double) temperatureSpinner.getValue();
        settings.maxTokens = (int) maxTokensSpinner.getValue();
    }

    @Override
    public void reset() {
        PluginSettings.State settings = PluginSettings.getInstance().getState();
        providerCombo.setSelectedItem(getProviderComboText(settings.llmProvider));
        apiKeyField.setText(settings.apiKey);
        apiBaseUrlField.setText(settings.apiBaseUrl);
        modelNameField.setText(settings.modelName);
        documentPathField.setText(settings.documentIndexPath);
        maxResultsSpinner.setValue(settings.maxRetrievalResults);
        thresholdSpinner.setValue(settings.relevanceThreshold);
        temperatureSpinner.setValue(settings.temperature);
        maxTokensSpinner.setValue(settings.maxTokens);
        modelPresetCombo.setSelectedItem("Custom");
    }

    /**
     * 从下拉框文本获取提供商代码
     */
    private String getProviderFromCombo(String comboText) {
        if (comboText == null) return "zhipu";
        if (comboText.contains("Zhipu") || comboText.contains("智谱")) return "zhipu";
        if (comboText.contains("OpenAI")) return "openai";
        if (comboText.contains("Ollama")) return "ollama";
        return "zhipu";
    }

    /**
     * 从提供商代码获取下拉框文本
     */
    private String getProviderComboText(String provider) {
        if (provider == null) return "Zhipu AI (智谱)";
        switch (provider) {
            case "zhipu": return "Zhipu AI (智谱)";
            case "openai": return "OpenAI Compatible";
            case "ollama": return "Local Ollama";
            default: return "Zhipu AI (智谱)";
        }
    }

    /**
     * 应用模型预设配置
     */
    private void applyModelPreset(String preset) {
        if (preset == null || preset.equals("Custom")) {
            return;
        }

        switch (preset) {
            case "GLM-4.5-Flash (推荐)":
                providerCombo.setSelectedItem("Zhipu AI (智谱)");
                apiBaseUrlField.setText("");  // Zhipu SDK 不需要 base URL
                modelNameField.setText("glm-4.5-flash");
                break;

            case "GLM-4":
                providerCombo.setSelectedItem("Zhipu AI (智谱)");
                apiBaseUrlField.setText("");
                modelNameField.setText("glm-4");
                break;

            case "GLM-4-Flash":
                providerCombo.setSelectedItem("Zhipu AI (智谱)");
                apiBaseUrlField.setText("");
                modelNameField.setText("glm-4-flash");
                break;

            case "GLM-3-Turbo":
                providerCombo.setSelectedItem("Zhipu AI (智谱)");
                apiBaseUrlField.setText("");
                modelNameField.setText("glm-3-turbo");
                break;

            case "OpenAI GPT-3.5":
                providerCombo.setSelectedItem("OpenAI Compatible");
                apiBaseUrlField.setText("https://api.openai.com/v1");
                modelNameField.setText("gpt-3.5-turbo");
                break;

            case "OpenAI GPT-4":
                providerCombo.setSelectedItem("OpenAI Compatible");
                apiBaseUrlField.setText("https://api.openai.com/v1");
                modelNameField.setText("gpt-4");
                break;

            case "Qwen-Turbo":
                providerCombo.setSelectedItem("OpenAI Compatible");
                apiBaseUrlField.setText("https://dashscope.aliyuncs.com/compatible-mode/v1");
                modelNameField.setText("qwen-turbo");
                break;

            case "Qwen-Plus":
                providerCombo.setSelectedItem("OpenAI Compatible");
                apiBaseUrlField.setText("https://dashscope.aliyuncs.com/compatible-mode/v1");
                modelNameField.setText("qwen-plus");
                break;

            case "Qwen-Max":
                providerCombo.setSelectedItem("OpenAI Compatible");
                apiBaseUrlField.setText("https://dashscope.aliyuncs.com/compatible-mode/v1");
                modelNameField.setText("qwen-max");
                break;

            case "Local Ollama":
                providerCombo.setSelectedItem("Local Ollama");
                apiBaseUrlField.setText("http://localhost:11434/v1");
                modelNameField.setText("qwen:7b");
                apiKeyField.setText("ollama");
                break;
        }
    }
}

