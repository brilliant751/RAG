package com.example.plugin.config;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 插件设置持久化存储
 */
@State(
        name = "RAGPluginSettings",
        storages = @Storage("RAGPluginSettings.xml")
)
public class PluginSettings implements PersistentStateComponent<PluginSettings.State> {

    private State state = new State();

    public static PluginSettings getInstance() {
        return ApplicationManager.getApplication().getService(PluginSettings.class);
    }

    @Nullable
    @Override
    public State getState() {
        return state;
    }

    @Override
    public void loadState(@NotNull State state) {
        this.state = state;
    }

    public static class State {
        // LLM 提供商类型: "openai", "zhipu", "qwen"
        public String llmProvider = "zhipu";

        // OpenAI/通用 API 配置
        public String apiKey = "";
        public String apiBaseUrl = "https://api.openai.com/v1";
        public String modelName = "glm-4.5-flash";

        // 文档索引路径
        public String documentIndexPath = "";

        // RAG 配置
        public int maxRetrievalResults = 10;  // 增加到 10 以显示更多课程内容
        public double relevanceThreshold = 0.3;  // 降低阈值以包含更多相关内容

        // 模型参数
        public double temperature = 0.7;
        public int maxTokens = 1000;
    }
}