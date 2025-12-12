package com.example.plugin.service;

import ai.z.openapi.ZhipuAiClient;
import ai.z.openapi.service.model.ChatCompletionCreateParams;
import ai.z.openapi.service.model.ChatCompletionResponse;
import ai.z.openapi.service.model.ChatMessage;
import ai.z.openapi.service.model.ChatMessageRole;
import com.example.plugin.config.PluginSettings;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Zhipu AI LLM 服务，使用 zai-sdk
 * 支持 GLM-4.5-flash 等模型
 */
public class ZhipuLLMService {

    private ZhipuAiClient client;

    public ZhipuLLMService() {
        // 延迟初始化
    }

    /**
     * 初始化客户端
     */
    private void initializeClient() {
        if (client == null) {
            PluginSettings.State settings = PluginSettings.getInstance().getState();

            if (settings.apiKey == null || settings.apiKey.isEmpty()) {
                throw new IllegalStateException("API Key is not configured. Please set it in the plugin settings.");
            }

            // 注意：ZhipuAiClient SDK 使用默认超时设置
            // 如果遇到超时问题，需要升级 SDK 版本或联系 SDK 提供方
            client = ZhipuAiClient.builder()
                    .apiKey(settings.apiKey)
                    .build();
        }
    }

    /**
     * 发送聊天请求到 Zhipu AI
     */
    public String chat(List<Message> messages) throws IOException {
        initializeClient();

        PluginSettings.State settings = PluginSettings.getInstance().getState();

        // 转换消息格式
        List<ChatMessage> zhipuMessages = new ArrayList<>();
        for (Message msg : messages) {
            ChatMessage chatMessage = ChatMessage.builder()
                    .role(convertRole(msg.role))
                    .content(msg.content)
                    .build();
            zhipuMessages.add(chatMessage);
        }

        // 创建请求参数
        ChatCompletionCreateParams request = ChatCompletionCreateParams.builder()
                .model(settings.modelName)
                .messages(zhipuMessages)
                .build();

        // 发送请求
        try {
            ChatCompletionResponse response = client.chat().createChatCompletion(request);

            if (response.isSuccess() && response.getData() != null) {
                Object content = response.getData().getChoices().get(0).getMessage().getContent();
                return content != null ? content.toString() : "";
            } else {
                String errorMsg = response.getMsg() != null ? response.getMsg() : "Unknown error";
                throw new IOException("Zhipu AI API error: " + errorMsg);
            }
        } catch (Exception e) {
            throw new IOException("Failed to call Zhipu AI API: " + e.getMessage(), e);
        }
    }

    /**
     * 转换角色字符串
     */
    private String convertRole(String role) {
        switch (role.toLowerCase()) {
            case "system":
                return ChatMessageRole.SYSTEM.value();
            case "user":
                return ChatMessageRole.USER.value();
            case "assistant":
                return ChatMessageRole.ASSISTANT.value();
            default:
                return ChatMessageRole.USER.value();
        }
    }

    /**
     * 简单的消息类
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

