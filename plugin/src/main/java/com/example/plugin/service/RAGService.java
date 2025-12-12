package com.example.plugin.service;

import com.example.plugin.config.PluginSettings;
import com.example.plugin.model.ChatMessage;
import com.example.plugin.model.DocumentChunk;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * RAG 服务，整合文档检索和 LLM 生成
 */
public class RAGService {

    private final VectorStoreService vectorStore;
    private final UnifiedLLMService llmService;
    private final List<ChatMessage> conversationHistory;

    public RAGService() {
        this.vectorStore = new VectorStoreService();
        this.llmService = new UnifiedLLMService();
        this.conversationHistory = new ArrayList<>();
    }

    /**
     * 索引文档块
     */
    public void indexDocuments(List<DocumentChunk> chunks) {
        vectorStore.addChunks(chunks);
    }

    /**
     * 处理用户问题并生成答案
     */
    public ChatMessage askQuestion(String question) throws IOException {
        return askQuestion(question, null);
    }

    /**
     * 处理用户问题并生成答案（带代码上下文）
     */
    public ChatMessage askQuestion(String question, String codeContext) throws IOException {
        PluginSettings.State settings = PluginSettings.getInstance().getState();

        // 智能调整检索数量
        int retrievalCount = settings.maxRetrievalResults;

        // 如果问题包含"大纲"、"梳理"、"所有"、"全部"等关键词，增加检索数量
        String lowerQuestion = question.toLowerCase();
        if (lowerQuestion.contains("大纲") || lowerQuestion.contains("梳理") ||
            lowerQuestion.contains("所有") || lowerQuestion.contains("全部") ||
            lowerQuestion.contains("outline") || lowerQuestion.contains("all") ||
            lowerQuestion.contains("summary") || lowerQuestion.contains("overview")) {
            retrievalCount = Math.max(20, retrievalCount);  // 至少返回 20 个
            System.out.println("ℹ️  Detected outline/summary query, increasing retrieval count to " + retrievalCount);
        }

        // 1. 检索相关文档
        List<DocumentChunk> relevantChunks = vectorStore.retrieve(
            question,
            retrievalCount,
            settings.relevanceThreshold
        );

        // 2. 构建提示词
        String prompt = buildPrompt(question, relevantChunks, codeContext);

        // 3. 构建消息列表
        List<UnifiedLLMService.Message> messages = new ArrayList<>();

        // 添加系统提示
        messages.add(UnifiedLLMService.systemMessage(getSystemPrompt()));

        // 添加历史对话（最近5轮）
        int historyStart = Math.max(0, conversationHistory.size() - 10);
        for (int i = historyStart; i < conversationHistory.size(); i++) {
            ChatMessage msg = conversationHistory.get(i);
            if (msg.getRole() == ChatMessage.Role.USER) {
                messages.add(UnifiedLLMService.userMessage(msg.getContent()));
            } else if (msg.getRole() == ChatMessage.Role.ASSISTANT) {
                messages.add(UnifiedLLMService.assistantMessage(msg.getContent()));
            }
        }

        // 添加当前问题
        messages.add(UnifiedLLMService.userMessage(prompt));

        // 4. 调用 LLM
        String answer = llmService.chat(messages);

        // 5. 添加引用信息
        String answerWithCitations = addCitations(answer, relevantChunks);

        // 6. 创建消息对象
        ChatMessage userMessage = new ChatMessage(ChatMessage.Role.USER, question);
        ChatMessage assistantMessage = new ChatMessage(
            ChatMessage.Role.ASSISTANT,
            answerWithCitations,
            relevantChunks
        );

        // 7. 保存到历史
        conversationHistory.add(userMessage);
        conversationHistory.add(assistantMessage);

        return assistantMessage;
    }

    /**
     * 构建提示词
     */
    private String buildPrompt(String question, List<DocumentChunk> chunks, String codeContext) {
        StringBuilder prompt = new StringBuilder();

        if (chunks.isEmpty()) {
            prompt.append("Question: ").append(question).append("\n\n");
            prompt.append("Note: No relevant course material was found. ");
            prompt.append("Please answer based on your general knowledge, ");
            prompt.append("and clearly indicate that this is not from course materials.\n");
        } else {
            prompt.append("Based on the following course materials, please answer the question.\n\n");
            prompt.append("Course Materials:\n");
            for (int i = 0; i < chunks.size(); i++) {
                DocumentChunk chunk = chunks.get(i);
                prompt.append(String.format("[Source %d - %s]\n", i + 1, chunk.getCitation()));
                prompt.append(chunk.getContent()).append("\n\n");
            }
            prompt.append("Question: ").append(question).append("\n");
        }

        if (codeContext != null && !codeContext.isEmpty()) {
            prompt.append("\nCode Context:\n```\n");
            prompt.append(codeContext);
            prompt.append("\n```\n");
        }

        return prompt.toString();
    }

    /**
     * 获取系统提示词
     */
    private String getSystemPrompt() {
        return "You are a helpful Teaching Assistant for a programming course. " +
               "Your role is to help students understand course materials and solve coding problems. " +
               "When answering questions:\n" +
               "1. If course materials are provided, prioritize information from them\n" +
               "2. If no course materials are found, clearly state that and provide general knowledge\n" +
               "3. Always cite your sources when using course materials\n" +
               "4. Be clear, concise, and educational in your responses\n" +
               "5. If code context is provided, consider it in your answer";
    }

    /**
     * 添加引用信息
     */
    private String addCitations(String answer, List<DocumentChunk> chunks) {
        if (chunks.isEmpty()) {
            return answer;
        }

        StringBuilder result = new StringBuilder(answer);
        result.append("\n\n---\n**Sources:**\n");

        for (int i = 0; i < chunks.size(); i++) {
            DocumentChunk chunk = chunks.get(i);
            result.append(String.format("%d. %s (Relevance: %.2f)\n",
                    i + 1,
                    chunk.getCitation(),
                    chunk.getRelevanceScore()));
        }

        return result.toString();
    }

    /**
     * 清空对话历史
     */
    public void clearHistory() {
        conversationHistory.clear();
    }

    /**
     * 清空文档索引
     */
    public void clearIndex() {
        vectorStore.clear();
    }

    /**
     * 获取索引的文档数量
     */
    public int getIndexedDocumentCount() {
        return vectorStore.size();
    }

    /**
     * 获取对话历史
     */
    public List<ChatMessage> getConversationHistory() {
        return new ArrayList<>(conversationHistory);
    }
}

