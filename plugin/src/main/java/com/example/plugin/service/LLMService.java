package com.example.plugin.service;

import com.example.plugin.config.PluginSettings;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import okhttp3.*;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * LLM 服务，与 OpenAI API 交互
 */
public class LLMService {

    private final OkHttpClient client;
    private final Gson gson;
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    public LLMService() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)      // 连接超时: 60秒
                .readTimeout(300, TimeUnit.SECONDS)        // 读取超时: 5分钟（用于长时间生成任务）
                .writeTimeout(60, TimeUnit.SECONDS)        // 写入超时: 60秒
                .build();
        this.gson = new Gson();
    }

    /**
     * 发送聊天请求到 LLM
     */
    public String chat(List<Message> messages) throws IOException {
        PluginSettings.State settings = PluginSettings.getInstance().getState();

        if (settings.apiKey == null || settings.apiKey.isEmpty()) {
            throw new IllegalStateException("API Key is not configured. Please set it in the plugin settings.");
        }

        JsonObject requestBody = buildRequestBody(messages, settings);

        Request request = new Request.Builder()
                .url(settings.apiBaseUrl + "/chat/completions")
                .addHeader("Authorization", "Bearer " + settings.apiKey)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(gson.toJson(requestBody), JSON))
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Unexpected response code: " + response.code() +
                        " - " + response.body().string());
            }

            String responseBody = response.body().string();
            JsonObject jsonResponse = gson.fromJson(responseBody, JsonObject.class);

            return jsonResponse
                    .getAsJsonArray("choices")
                    .get(0)
                    .getAsJsonObject()
                    .getAsJsonObject("message")
                    .get("content")
                    .getAsString();
        }
    }

    /**
     * 构建请求体
     */
    private JsonObject buildRequestBody(List<Message> messages, PluginSettings.State settings) {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("model", settings.modelName);
        requestBody.addProperty("temperature", settings.temperature);
        requestBody.addProperty("max_tokens", settings.maxTokens);

        JsonArray messagesArray = new JsonArray();
        for (Message message : messages) {
            JsonObject messageObj = new JsonObject();
            messageObj.addProperty("role", message.role);
            messageObj.addProperty("content", message.content);
            messagesArray.add(messageObj);
        }
        requestBody.add("messages", messagesArray);

        return requestBody;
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

