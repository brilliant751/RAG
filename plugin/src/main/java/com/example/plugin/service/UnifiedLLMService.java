package com.example.plugin.service;

import com.example.plugin.config.PluginSettings;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 统一的 LLM 服务工厂和代理类
 * 根据配置自动选择使用 ZhipuLLMService 或 LLMService
 */
public class UnifiedLLMService {

    private ZhipuLLMService zhipuService;
    private LLMService openaiService;

    public UnifiedLLMService() {
        // 延迟初始化
    }

    /**
     * 发送聊天请求，自动选择对应的服务
     */
    public String chat(List<Message> messages) throws IOException {
        PluginSettings.State settings = PluginSettings.getInstance().getState();
        String provider = settings.llmProvider != null ? settings.llmProvider : "zhipu";

        switch (provider) {
            case "zhipu":
                return chatWithZhipu(messages);
            case "openai":
            case "ollama":
            default:
                return chatWithOpenAI(messages);
        }
    }

    /**
     * 使用 Zhipu AI 服务
     */
    private String chatWithZhipu(List<Message> messages) throws IOException {
        if (zhipuService == null) {
            zhipuService = new ZhipuLLMService();
        }

        // 转换消息格式
        List<ZhipuLLMService.Message> zhipuMessages = new ArrayList<>();
        for (Message msg : messages) {
            zhipuMessages.add(new ZhipuLLMService.Message(msg.role, msg.content));
        }

        return zhipuService.chat(zhipuMessages);
    }

    /**
     * 使用 OpenAI 兼容服务
     */
    private String chatWithOpenAI(List<Message> messages) throws IOException {
        if (openaiService == null) {
            openaiService = new LLMService();
        }

        // 转换消息格式
        List<LLMService.Message> openaiMessages = new ArrayList<>();
        for (Message msg : messages) {
            openaiMessages.add(new LLMService.Message(msg.role, msg.content));
        }

        return openaiService.chat(openaiMessages);
    }

    /**
     * 统一的消息类
     */
    public static class Message {
        public String role;
        public String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    /**
     * 创建系统消息
     */
    public static Message systemMessage(String content) {
        return new Message("system", content);
    }

    /**
     * 创建用户消息
     */
    public static Message userMessage(String content) {
        return new Message("user", content);
    }

    /**
     * 创建助手消息
     */
    public static Message assistantMessage(String content) {
        return new Message("assistant", content);
    }
}

